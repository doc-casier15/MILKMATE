package com.milkmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.milkmate.app.data.local.entity.VendorEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VendorDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(vendor: VendorEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vendors: List<VendorEntity>)

    @Update
    suspend fun update(vendor: VendorEntity)

    @Delete
    suspend fun delete(vendor: VendorEntity)

    @Query("DELETE FROM vendors")
    suspend fun deleteAll()

    @Query("SELECT * FROM vendors WHERE id = :id")
    suspend fun getById(id: Long): VendorEntity?

    @Query("SELECT * FROM vendors ORDER BY isDefault DESC, name ASC")
    fun observeAll(): Flow<List<VendorEntity>>

    @Query("SELECT * FROM vendors ORDER BY isDefault DESC, name ASC")
    suspend fun getAllOnce(): List<VendorEntity>

    @Query("SELECT * FROM vendors WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefault(): VendorEntity?

    @Query("SELECT * FROM vendors WHERE isDefault = 1 LIMIT 1")
    fun observeDefault(): Flow<VendorEntity?>

    @Query("SELECT COUNT(*) FROM vendors")
    suspend fun count(): Int

    @Query("UPDATE vendors SET isDefault = 0")
    suspend fun clearDefaults()

    @Query("UPDATE vendors SET isDefault = 1 WHERE id = :id")
    suspend fun setDefault(id: Long)
}
