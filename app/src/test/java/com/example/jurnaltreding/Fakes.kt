package com.example.jurnaltreding

import com.example.jurnaltreding.data.local.JournalEntry
import com.example.jurnaltreding.data.local.User
import com.example.jurnaltreding.data.remote.StockQuotes
import com.example.jurnaltreding.data.repository.AuthResult
import com.example.jurnaltreding.data.repository.JournalRepository
import com.example.jurnaltreding.data.repository.StockRepository
import com.example.jurnaltreding.data.repository.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** Mengganti Dispatchers.Main supaya viewModelScope bisa dijalankan di test JVM. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(UnconfinedTestDispatcher())
    override fun finished(description: Description) = Dispatchers.resetMain()
}

class FakeUserRepository(
    userId: Long? = 1L,
    user: User? = User(id = 1, name = "Rama", email = "rama@mail.com", passwordHash = "h", salt = "s")
) : UserRepository {
    private val userIdFlow = MutableStateFlow(userId)
    private val userFlow = MutableStateFlow(user)

    var loginResult: AuthResult = AuthResult.Success
    var loginError: Exception? = null
    var loginCalls = 0

    override val currentUserId: Flow<Long?> = userIdFlow
    override fun observeCurrentUser(): Flow<User?> = userFlow

    override suspend fun login(email: String, password: String): AuthResult {
        loginCalls++
        loginError?.let { throw it }
        return loginResult
    }

    override suspend fun register(name: String, email: String, password: String) = AuthResult.Success
    override suspend fun updateProfile(name: String, investingStyle: String?) = Unit
    override suspend fun logout() { userIdFlow.value = null }
}

class FakeJournalRepository(initial: List<JournalEntry> = emptyList()) : JournalRepository {
    private val entries = MutableStateFlow(initial)

    /** Diisi untuk mensimulasikan kegagalan database. */
    var writeError: Exception? = null
    var readError: Exception? = null
    var addCalls = 0

    override fun observeEntries(userId: Long): Flow<List<JournalEntry>> {
        readError?.let { error -> return flow { throw error } }
        return entries.map { list -> list.filter { it.userId == userId }.sortedByDescending { it.buyDate } }
    }

    override fun observeEntry(userId: Long, entryId: Long): Flow<JournalEntry?> =
        entries.map { list -> list.firstOrNull { it.id == entryId && it.userId == userId } }

    override suspend fun addEntry(entry: JournalEntry): Long {
        addCalls++
        writeError?.let { throw it }
        val id = (entries.value.maxOfOrNull { it.id } ?: 0L) + 1
        entries.value = entries.value + entry.copy(id = id)
        return id
    }

    override suspend fun updateEntry(entry: JournalEntry) {
        writeError?.let { throw it }
        entries.value = entries.value.map { if (it.id == entry.id) entry else it }
    }

    override suspend fun deleteEntry(userId: Long, entryId: Long) {
        entries.value = entries.value.filterNot { it.id == entryId && it.userId == userId }
    }

    val all: List<JournalEntry> get() = entries.value
}

class FakeStockRepository : StockRepository {
    private val prices = MutableStateFlow<Map<String, Long>>(emptyMap())
    val requestedCodes = mutableListOf<Set<String>>()

    override val latestPrices: StateFlow<Map<String, Long>> = prices.asStateFlow()
    override suspend fun cachedQuotes(): StockQuotes? = null
    override suspend fun refreshQuotes(): StockQuotes = throw java.io.IOException("offline")
    override suspend fun ensurePrices(codes: Set<String>, forceRefresh: Boolean) {
        requestedCodes += codes
    }

    fun setPrices(map: Map<String, Long>) { prices.value = map }
}
