package com.sosauce.chocola.core.presentation.components.dialogs

import android.app.Application
import android.app.PendingIntent
import android.app.RecoverableSecurityException
import android.content.ContentProviderOperation
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.result.ActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.annotation.RequiresApi
import androidx.compose.ui.util.fastForEach
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DeletionViewModel(
    private val application: Application
) : AndroidViewModel(application) {


    private val _legacyEvents = Channel<LegacyDeletionEvent>(Channel.BUFFERED)
    val legacyEvents = _legacyEvents.receiveAsFlow()
    private var legacyPending = emptyList<Uri>()
    private var legacyIndex = 0
    private var legacyRunning = false
    private var legacyWaitingForPermission = false

    /**
     * Unified function to delete tracks on any API
     */
    fun deleteTrack(
        tracks: List<Uri>,
        launcher: ManagedActivityResultLauncher<IntentSenderRequest, ActivityResult>
    ) {
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            if (legacyRunning) return
            legacyRunning = true
            legacyPending = tracks.toList()
            legacyIndex = 0
            continueLegacyDeletion()
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    deleteTrackAndroid11Plus(tracks, launcher)
                } else {
                    deleteTrackBelowAndroid10(tracks)
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun deleteTrackAndroid11Plus(
        uris: List<Uri>,
        launcher: ManagedActivityResultLauncher<IntentSenderRequest, ActivityResult>
    ) {
        val intentSender = MediaStore.createDeleteRequest(
            application.contentResolver,
            uris
        ).intentSender

        launcher.launch(IntentSenderRequest.Builder(intentSender).build())
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun continueLegacyDeletion(afterApproval: Boolean = false) {
        viewModelScope.launch {
            var approved = afterApproval
            while (legacyIndex < legacyPending.size) {
                try {
                    val uri = legacyPending[legacyIndex]
                    val deleted = withContext(Dispatchers.IO) {
                        application.contentResolver.delete(uri, null, null)
                    }
                    if (deleted <= 0) {
                        finishLegacyDeletion(LegacyDeletionEvent.Failed)
                        return@launch
                    }
                    legacyIndex++
                    approved = false
                } catch (exception: RecoverableSecurityException) {
                    if (approved) {
                        finishLegacyDeletion(LegacyDeletionEvent.Failed)
                    } else {
                        legacyWaitingForPermission = true
                        _legacyEvents.send(LegacyDeletionEvent.RequestPermission(exception.userAction.actionIntent))
                    }
                    return@launch
                } catch (exception: java.util.concurrent.CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    Log.w("DeletionViewModel", "Unable to delete track", exception)
                    finishLegacyDeletion(LegacyDeletionEvent.Failed)
                    return@launch
                }
            }
            finishLegacyDeletion(LegacyDeletionEvent.Completed)
        }
    }

    fun onLegacyPermissionResult(granted: Boolean) {
        if (!legacyRunning || !legacyWaitingForPermission) return
        legacyWaitingForPermission = false
        if (granted) continueLegacyDeletion(afterApproval = true)
        else finishLegacyDeletion(LegacyDeletionEvent.Failed)
    }

    private fun finishLegacyDeletion(event: LegacyDeletionEvent) {
        legacyRunning = false
        legacyWaitingForPermission = false
        legacyPending = emptyList()
        legacyIndex = 0
        _legacyEvents.trySend(event)
    }

    fun deleteTrackBelowAndroid10(uris: List<Uri>) {

        val ops = ArrayList<ContentProviderOperation>()
        uris.fastForEach {
            ops.add(
                ContentProviderOperation.newDelete(it).build()
            )
        }

        application.contentResolver.applyBatch(MediaStore.AUTHORITY, ops)
    }


}

sealed interface LegacyDeletionEvent {
    data class RequestPermission(val intent: PendingIntent) : LegacyDeletionEvent
    data object Completed : LegacyDeletionEvent
    data object Failed : LegacyDeletionEvent
}
