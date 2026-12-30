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

package com.itsaky.androidide.fragments.output

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import com.itsaky.androidide.R
import com.itsaky.androidide.preferences.internal.DevOpsPreferences
import com.itsaky.androidide.services.log.ConnectionObserverParams
import com.itsaky.androidide.services.log.LogReceiverImpl
import com.itsaky.androidide.services.log.LogReceiverService
import com.itsaky.androidide.services.log.LogReceiverServiceConnection
import com.itsaky.androidide.services.log.lookupLogService
import org.slf4j.LoggerFactory
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Fragment to show application logs.
 * @author Akash Yadav
 */
class AppLogFragment : LogViewFragment() {

  private val isBoundToLogReceiver = AtomicBoolean(false)

  private var logServiceConnection: LogReceiverServiceConnection? = null
  private var logReceiverImpl: LogReceiverImpl? = null

  private val logServiceConnectionObserver: (ConnectionObserverParams) -> Unit = { params ->
    val isBound = isBoundToLogReceiver.get()
    if (!isBound && params.totalConnections > 0) {
      // log receiver has been connected to one or more log senders
      // bind to the receiver and notify senders to start reading logs
      bindToLogReceiver()
    } else if (isBound && params.totalConnections == 0) {
      // all log senders have been disconnected from the log receiver
      // unbind from the log receiver
      unbindFromLogReceiver()
    }
  }

  companion object {

    private val log = LoggerFactory.getLogger(AppLogFragment::class.java)
  }

  override fun isSimpleFormattingEnabled() = false
  override fun getFilename() = "app_logs"

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)
    emptyStateViewModel.emptyMessage.value = if (DevOpsPreferences.logsenderEnabled) {
      getString(R.string.msg_emptyview_applogs)
    } else {
      getString(R.string.msg_logsender_disabled)
    }

    registerLogConnectionObserver()
  }

  override fun onDestroyView() {
    super.onDestroyView()
    unregisterLogConnectionObserver()

    if (isBoundToLogReceiver.get()) {
      unbindFromLogReceiver()
    }
  }

  private fun registerLogConnectionObserver() {
    LogReceiverService.addConnectionObserver(logServiceConnectionObserver)
  }

  private fun unregisterLogConnectionObserver() {
    LogReceiverService.removeConnectionObserver(logServiceConnectionObserver)
  }

  private fun bindToLogReceiver() {
    try {
      if (!DevOpsPreferences.logsenderEnabled) {
        log.info("LogSender is disabled. LogReceiver service won't be started...")

        // release the connection listener
        logServiceConnection?.onConnected = null
        return
      }

      val context = context ?: return
      val intent = Intent(context, LogReceiverService::class.java).setAction(
        LogReceiverService.ACTION_CONNECT_LOG_CONSUMER)

      val serviceConnection = logServiceConnection ?: LogReceiverServiceConnection { binder ->
        logReceiverImpl = binder
        lookupLogService()?.setConsumer(this::appendLog)
      }.also { serviceConnection ->
        logServiceConnection = serviceConnection
      }

      // do not auto create the service with BIND_AUTO_CREATE
      check(context.bindService(intent, serviceConnection, Context.BIND_IMPORTANT))
      this.isBoundToLogReceiver.set(true)
      log.info("LogReceiver service is being started")
    } catch (err: Throwable) {
      log.error("Failed to start LogReceiver service", err)
    }
  }

  private fun unbindFromLogReceiver() {
    try {
      if (!DevOpsPreferences.logsenderEnabled) {
        return
      }

      lookupLogService()?.setConsumer(null)
      logReceiverImpl?.disconnectAll()

      val serviceConnection = logServiceConnection ?: run {
        log.warn("Trying to unbind from LogReceiverService, but ServiceConnection is null")
        return
      }

      val context = context ?: return
      context.unbindService(serviceConnection)

      this.isBoundToLogReceiver.set(false)
      log.info("Unbound from LogReceiver service")
    } catch (e: Exception) {
      log.error("Failed to unbind from LogReceiver service")
    } finally {
      this.logServiceConnection?.onConnected = null
      this.logServiceConnection = null

      this.logReceiverImpl = null
    }
  }
}