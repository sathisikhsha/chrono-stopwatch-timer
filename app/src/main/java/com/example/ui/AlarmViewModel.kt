package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmAlertManager
import com.example.alarm.AlarmEntity
import com.example.alarm.AlarmRepository
import com.example.alarm.AlarmScheduler
import com.example.alarm.ChronoDatabase
import com.example.alarm.RingingAlarmInfo
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class AlarmEditorState(
    val editingId: Int? = null,
    val hour: Int = 7,
    val minute: Int = 0,
    val label: String = "",
    val repeatDaysMask: Int = 0,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val snoozeMinutes: Int = 5,
)

sealed interface AlarmUiFeedback {
    data class AlarmSaved(val hour: Int, val minute: Int) : AlarmUiFeedback
    data class AlarmSnoozed(val minutes: Int) : AlarmUiFeedback
}

class AlarmViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = AlarmRepository(ChronoDatabase.getInstance(appContext).alarmDao())

    val alarms: StateFlow<List<AlarmEntity>> = repository.alarms
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val ringingAlarm: StateFlow<RingingAlarmInfo?> = AlarmAlertManager.ringingAlarm

    private val _editorState = MutableStateFlow<AlarmEditorState?>(null)
    val editorState: StateFlow<AlarmEditorState?> = _editorState.asStateFlow()

    private val _feedback = MutableSharedFlow<AlarmUiFeedback>(extraBufferCapacity = 4)
    val feedback: SharedFlow<AlarmUiFeedback> = _feedback.asSharedFlow()

    init {
        AlarmAlertManager.ensureNotificationChannel(appContext)
    }

    fun openNewAlarmEditor() {
        val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 15) }
        _editorState.value = AlarmEditorState(
            editingId = null,
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
        )
    }

    fun openEditAlarmEditor(alarm: AlarmEntity) {
        _editorState.value = AlarmEditorState(
            editingId = alarm.id,
            hour = alarm.hour,
            minute = alarm.minute,
            label = alarm.label,
            repeatDaysMask = alarm.repeatDaysMask,
            soundEnabled = alarm.soundEnabled,
            vibrateEnabled = alarm.vibrateEnabled,
            snoozeMinutes = alarm.snoozeMinutes,
        )
    }

    fun closeEditor() {
        _editorState.value = null
    }

    fun saveAlarm(
        hour: Int,
        minute: Int,
        label: String,
        repeatDaysMask: Int,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean,
        snoozeMinutes: Int,
    ) {
        val editingId = _editorState.value?.editingId
        _editorState.value = null
        viewModelScope.launch {
            val entity = AlarmEntity(
                id = editingId ?: 0,
                hour = hour,
                minute = minute,
                label = label.trim(),
                isEnabled = true,
                repeatDaysMask = repeatDaysMask,
                soundEnabled = soundEnabled,
                vibrateEnabled = vibrateEnabled,
                snoozeMinutes = snoozeMinutes,
            )
            val savedId = if (editingId == null) {
                repository.insert(entity)
            } else {
                repository.update(entity)
                editingId
            }
            AlarmScheduler.scheduleAlarm(appContext, entity.copy(id = savedId))
            _feedback.tryEmit(AlarmUiFeedback.AlarmSaved(hour, minute))
        }
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(alarm.id, enabled)
            val updated = alarm.copy(isEnabled = enabled)
            if (enabled) {
                AlarmScheduler.scheduleAlarm(appContext, updated)
            } else {
                AlarmScheduler.cancelAlarm(appContext, alarm.id)
                if (AlarmAlertManager.ringingAlarm.value?.alarmId == alarm.id) {
                    AlarmAlertManager.stopRinging(appContext, alarm.id)
                }
            }
        }
    }

    fun deleteAlarm(alarmId: Int) {
        if (_editorState.value?.editingId == alarmId) {
            _editorState.value = null
        }
        viewModelScope.launch {
            AlarmScheduler.cancelAlarm(appContext, alarmId)
            if (AlarmAlertManager.ringingAlarm.value?.alarmId == alarmId) {
                AlarmAlertManager.stopRinging(appContext, alarmId)
            }
            repository.deleteById(alarmId)
        }
    }

    fun dismissRingingAlarm(info: RingingAlarmInfo) {
        AlarmAlertManager.stopRinging(appContext, info.alarmId)
    }

    fun snoozeRingingAlarm(info: RingingAlarmInfo) {
        AlarmAlertManager.snoozeActive(appContext, info)
        _feedback.tryEmit(AlarmUiFeedback.AlarmSnoozed(info.snoozeMinutes))
    }
}
