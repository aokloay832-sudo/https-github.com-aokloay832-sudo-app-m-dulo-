package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.model.SecurityLog
import com.example.util.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class SecurityModuleStatus {
    NOT_INSTALLED,
    DOWNLOADING,
    INSTALLED,
    UPDATING
}

data class SecurityUiState(
    val moduleStatus: SecurityModuleStatus = SecurityModuleStatus.NOT_INSTALLED,
    val downloadProgress: Float = 0f,
    val isBiometricEnabled: Boolean = true,
    val isPushPermissionGranted: Boolean = true,
    val isBannerVisible: Boolean = true,
    val lastVerificationTime: Long = System.currentTimeMillis(),
    val installedVersion: String = "v2.4.0-sec",
    val userToast: String? = null
)

class SecurityViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val logDao = db.securityLogDao()

    private val _uiState = MutableStateFlow(SecurityUiState())
    val uiState: StateFlow<SecurityUiState> = _uiState.asStateFlow()

    private val _logs = MutableStateFlow<List<SecurityLog>>(emptyList())
    val logs: StateFlow<List<SecurityLog>> = _logs.asStateFlow()

    init {
        viewModelScope.launch {
            logDao.getAllLogs().collectLatest { logList ->
                if (logList.isEmpty()) {
                    // Seed initial logs for authentic feel
                    logDao.insertLog(
                        SecurityLog(
                            title = "Módulo do Sistema Inicializado",
                            description = "Ambiente seguro carregado com token de hardware fictício.",
                            type = "INFO"
                        )
                    )
                    logDao.insertLog(
                        SecurityLog(
                            title = "Verificação de Biometria",
                            description = "Pronto para validação biométrica de segurança local.",
                            type = "SUCCESS"
                        )
                    )
                } else {
                    _logs.value = logList
                }
            }
        }
    }

    fun startModuleDownload() {
        if (_uiState.value.moduleStatus == SecurityModuleStatus.DOWNLOADING) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                moduleStatus = SecurityModuleStatus.DOWNLOADING,
                downloadProgress = 0f
            )

            logSystemEvent(
                "Início do Download do Módulo",
                "Baixando pacote criptografado do Módulo de Segurança (12.4 MB).",
                "INFO"
            )

            for (i in 1..100) {
                delay(35)
                val progress = i / 100f
                _uiState.value = _uiState.value.copy(downloadProgress = progress)
            }

            delay(200)
            _uiState.value = _uiState.value.copy(
                moduleStatus = SecurityModuleStatus.INSTALLED,
                downloadProgress = 1f,
                lastVerificationTime = System.currentTimeMillis(),
                userToast = "Módulo de Segurança instalado com sucesso!"
            )

            logSystemEvent(
                "Módulo de Segurança Instalado",
                "Proteção ativa com chave de criptografia local gerada.",
                "SUCCESS"
            )

            // Trigger notification
            NotificationHelper.showSecurityNotification(
                getApplication(),
                "Sentinel Shield",
                "Módulo de Segurança instalado e ativo em seu dispositivo!"
            )
        }
    }

    fun toggleBiometricSetting(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(isBiometricEnabled = enabled)
        viewModelScope.launch {
            logSystemEvent(
                "Configuração Biométrica Alterada",
                if (enabled) "Autenticação por Biometria ativada." else "Autenticação por Biometria desativada.",
                if (enabled) "SUCCESS" else "WARNING"
            )
        }
    }

    fun togglePushSetting(granted: Boolean) {
        _uiState.value = _uiState.value.copy(isPushPermissionGranted = granted)
        viewModelScope.launch {
            logSystemEvent(
                "Permissão de Notificações",
                if (granted) "Alertas de segurança em tempo real ativados." else "Alertas de segurança desativados.",
                if (granted) "INFO" else "WARNING"
            )
        }
    }

    fun triggerTestSecurityAlert(context: Context) {
        NotificationHelper.showSecurityNotification(
            context,
            "Sentinel Shield",
            "Clique aqui para realizar a validação biométrica!"
        )
        viewModelScope.launch {
            logSystemEvent(
                "Notificação Disparada",
                "Alerta de validação biométrica enviado para a barra do sistema.",
                "ALERT"
            )
        }
    }

    fun onBiometricAuthSuccess() {
        _uiState.value = _uiState.value.copy(
            lastVerificationTime = System.currentTimeMillis(),
            userToast = "Autenticação biométrica validada!"
        )
        viewModelScope.launch {
            logSystemEvent(
                "Autenticação Biométrica Confirmada",
                "Acesso validado com sucesso via Biometria do dispositivo.",
                "SUCCESS"
            )
        }
    }

    fun dismissBanner() {
        _uiState.value = _uiState.value.copy(isBannerVisible = false)
    }

    fun clearToast() {
        _uiState.value = _uiState.value.copy(userToast = null)
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            logDao.clearAllLogs()
            logSystemEvent("Logs Limpos", "Histórico de logs de segurança reiniciado pelo usuário.", "INFO")
        }
    }

    private suspend fun logSystemEvent(title: String, description: String, type: String) {
        logDao.insertLog(
            SecurityLog(
                title = title,
                description = description,
                type = type,
                timestamp = System.currentTimeMillis()
            )
        )
    }
}
