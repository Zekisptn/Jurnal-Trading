package com.example.jurnaltreding

import com.example.jurnaltreding.data.repository.AuthResult
import com.example.jurnaltreding.ui.auth.AuthField
import com.example.jurnaltreding.ui.auth.LoginViewModel
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @Test
    fun fieldKosongMenampilkanErrorDanTidakMemanggilRepository() {
        val repo = FakeUserRepository()
        val vm = LoginViewModel(repo)

        vm.login("", "")

        val state = vm.uiState.value
        assertNotNull(state.fieldErrors[AuthField.EMAIL])
        assertNotNull(state.fieldErrors[AuthField.PASSWORD])
        assertEquals(0, repo.loginCalls)
    }

    @Test
    fun formatEmailSalahDitolak() {
        val repo = FakeUserRepository()
        val vm = LoginViewModel(repo)

        vm.login("bukan-email", "rahasia123")

        assertNotNull(vm.uiState.value.fieldErrors[AuthField.EMAIL])
        assertEquals(0, repo.loginCalls)
    }

    @Test
    fun kredensialSalahMenampilkanPesanUmum() {
        val repo = FakeUserRepository().apply { loginResult = AuthResult.InvalidCredentials }
        val vm = LoginViewModel(repo)

        vm.login("rama@mail.com", "salah")

        assertEquals("Email atau password salah", vm.uiState.value.generalError)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun loginBerhasilTidakAdaError() {
        val repo = FakeUserRepository()
        val vm = LoginViewModel(repo)

        vm.login("rama@mail.com", "benar123")

        assertEquals(1, repo.loginCalls)
        assertNull(vm.uiState.value.generalError)
        assertTrue(vm.uiState.value.fieldErrors.isEmpty())
    }

    @Test
    fun kegagalanDatabaseDitampilkanTanpaCrash() {
        val repo = FakeUserRepository().apply { loginError = IOException("disk penuh") }
        val vm = LoginViewModel(repo)

        vm.login("rama@mail.com", "benar123")

        assertEquals("Gagal masuk. Coba lagi.", vm.uiState.value.generalError)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun mengubahIsianMenghapusErrorField() {
        val vm = LoginViewModel(FakeUserRepository())
        vm.login("", "")

        vm.clearError(AuthField.EMAIL)

        assertNull(vm.uiState.value.fieldErrors[AuthField.EMAIL])
        assertNotNull(vm.uiState.value.fieldErrors[AuthField.PASSWORD])
    }
}
