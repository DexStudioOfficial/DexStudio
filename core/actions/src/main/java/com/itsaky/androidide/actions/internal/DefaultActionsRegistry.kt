/*
 *  This file is part of AndroidIDE.
 *
 *  AndroidIDE is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  AndroidIDE is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *   along with AndroidIDE.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.itsaky.androidide.actions.internal

import android.view.Menu
import android.view.MenuItem
import com.google.auto.service.AutoService
import com.itsaky.androidide.actions.ActionData
import com.itsaky.androidide.actions.ActionItem
import com.itsaky.androidide.actions.ActionMenu
import com.itsaky.androidide.actions.ActionsRegistry
import com.itsaky.androidide.actions.FillMenuParams
import com.itsaky.androidide.actions.OnActionClickListener
import com.itsaky.androidide.actions.locations.CodeActionsMenu
import com.itsaky.androidide.utils.withStopWatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Default implementation for the [ActionsRegistry]
 *
 * @author Akash Yadav
 */
@AutoService(ActionsRegistry::class)
class DefaultActionsRegistry : ActionsRegistry() {

  private val actions = ConcurrentHashMap<String, ConcurrentHashMap<String, ActionItem>>()
  private val listeners = CopyOnWriteArraySet<ActionExecListener>()

  private val actionsCoroutineScope = CoroutineScope(
    SupervisorJob() +
      Dispatchers.Default +
      CoroutineName("DefaultActionsRegistry") +
      CoroutineExceptionHandler { _, error ->
        log.error("Unhandled exception in DefaultActionsRegistry scope", error)
      }
  )

  companion object {
    private val log = LoggerFactory.getLogger(DefaultActionsRegistry::class.java)
  }

  init {
    registerAction(CodeActionsMenu)
  }

  override fun getActions(location: ActionItem.Location): MutableMap<String, ActionItem> {
    return actions.computeIfAbsent(location.id) { ConcurrentHashMap() }
  }

  override fun registerAction(action: ActionItem): Boolean {
    val actions = getActions(action.location)
    val older = actions.put(action.id, action)
    if (older != null && older !== action) {
      older.destroy()
    }
    return true
  }

  override fun unregisterAction(action: ActionItem): Boolean {
    val actions = getActions(action.location)
    val older = actions.remove(action.id)
    if (older != null) {
      older.destroy()
      return true
    }

    return false
  }

  override fun unregisterAction(id: String): Boolean {
    for (locations in this.actions.values) {
      val older = locations.remove(id)
      if (older != null) {
        older.destroy()
        return true
      }
    }

    return false
  }

  override fun findAction(location: ActionItem.Location, id: String): ActionItem? =
    actions[location.id]?.get(id)

  override fun findAction(location: ActionItem.Location, itemId: Int): ActionItem? {
    val locationActions = actions[location.id] ?: return null
    for (action in locationActions) {
      if (action.value.itemId == itemId) {
        return action.value
      }
    }

    return null
  }

  override fun clearActions(location: ActionItem.Location) {
    val actions = getActions(location)
    actions.forEach { it.value.destroy() }
    actions.clear()
  }

  override fun registerActionExecListener(listener: ActionExecListener) {
    listeners.add(listener)
  }

  override fun unregisterActionExecListener(listener: ActionExecListener) {
    listeners.remove(listener)
  }

  override fun fillMenu(params: FillMenuParams) {
    val (data, location, menu, onClickListener) = params
    val actions = getActions(location)

    for (action in actions.values) {
      action.prepare(data)

      if (!action.visible) {
        continue
      }
      addActionToMenu(menu, action, data, onClickListener)
    }
  }

  private fun addActionToMenu(
    menu: Menu,
    action: ActionItem,
    data: ActionData,
    onClickListener: OnActionClickListener
  ) {

    val item: MenuItem = if (action is ActionMenu) {
      val sub = menu.addSubMenu(Menu.NONE, action.itemId, action.order, action.label)

      var shouldBeEnabled = false
      for (subItem in action.children) {
        subItem.prepare(data)
        if (subItem.visible) {
          addActionToMenu(sub, subItem, data, onClickListener)
        }

        if (action.enabled && subItem.enabled && !shouldBeEnabled) {
          shouldBeEnabled = true
        }
      }

      action.enabled = shouldBeEnabled
      sub.item
    } else {
      menu.add(Menu.NONE, action.itemId, action.order, action.label)
    }

    item.isEnabled = action.enabled

    // mutate() so that the color filter and alpha do not leak to other users of the same drawable
    item.icon = action.icon?.mutate()?.apply {
      colorFilter = action.createColorFilter(data)
      alpha = if (action.enabled) 255 else 76
    }

    var showAsAction = action.getShowAsActionFlags(data)
    if (showAsAction == -1) {
      showAsAction = if (action.icon != null) {
        MenuItem.SHOW_AS_ACTION_IF_ROOM
      } else {
        MenuItem.SHOW_AS_ACTION_NEVER
      }
    }

    if (!action.enabled) {
      showAsAction = MenuItem.SHOW_AS_ACTION_NEVER
    }

    item.setShowAsAction(showAsAction)

    action.createActionView(data)?.let { item.actionView = it }

    if (action !is ActionMenu) {
      item.setOnMenuItemClickListener {
        onClickListener.onClick(this, action, it, data)
      }
    }
  }

  /** Executes the given action item with the given [data]. */
  override fun executeAction(action: ActionItem, data: ActionData): Job {
    val onMainThread = action.requiresUIThread
    val context = if (onMainThread) Dispatchers.Main.immediate else Dispatchers.Default
    return actionsCoroutineScope.launch(context) {
      try {
        val result = withStopWatch("Action '${action.id}'") {
          action.execAction(data)
        }

        val post = fun() = run {
          action.postExec(data, result)
          notifyActionExec(action, result)
        }

        if (onMainThread) {
          post()
        } else {
          withContext(Dispatchers.Main.immediate) {
            post()
          }
        }
      } catch (cancel: CancellationException) {
        throw cancel
      } catch (error: Throwable) {
        log.error("An error occurred when performing action '{}'", action.id, error)
      }
    }
  }

  private fun notifyActionExec(action: ActionItem, result: Any) {
    for (listener in listeners) {
      listener.onExec(action, result)
    }
  }
}
