package com.example

import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Process
import android.util.Log
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

class DoinondinApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        val isCrashProcess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getProcessName().endsWith(":crash")
        } else {
            false
        }
        if (!isCrashProcess) {
            installCrashHandler()
        }
    }

    private fun installCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                Log.e("DoinondinCrash", "Uncaught exception on thread ${thread.name}", throwable)
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val trace = sw.toString().take(6000)
                val summary = "${throwable::class.java.simpleName}: ${throwable.message.orEmpty()}"

                val intent = Intent(this, CrashReportActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                    )
                    putExtra(CrashReportActivity.EXTRA_ERROR_SUMMARY, summary)
                    putExtra(CrashReportActivity.EXTRA_STACK_TRACE, trace)
                }
                startActivity(intent)
                Process.killProcess(Process.myPid())
                exitProcess(10)
            } catch (handlerError: Throwable) {
                Log.e("DoinondinCrash", "Failed to show CrashReportActivity", handlerError)
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
