package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.personaldashboard.core.database.entity.AccountEntity

/** Accounts are looked up by their own identifier; there is no list-all query. */
@Dao
interface AccountDao {
    @Upsert
    suspend fun upsert(account: AccountEntity)

    @Query("SELECT * FROM accounts WHERE id = :accountId")
    suspend fun getById(accountId: String): AccountEntity?

    @Query("DELETE FROM accounts WHERE id = :accountId")
    suspend fun deleteById(accountId: String)
}
