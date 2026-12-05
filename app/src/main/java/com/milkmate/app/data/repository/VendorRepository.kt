package com.milkmate.app.data.repository

import com.milkmate.app.data.local.dao.VendorDao
import com.milkmate.app.data.local.entity.VendorEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VendorRepository @Inject constructor(
    private val vendorDao: VendorDao
) {
    fun observeAll(): Flow<List<VendorEntity>> = vendorDao.observeAll()

    fun observeDefault(): Flow<VendorEntity?> = vendorDao.observeDefault()

    suspend fun getById(id: Long): VendorEntity? = vendorDao.getById(id)

    suspend fun getAllOnce(): List<VendorEntity> = vendorDao.getAllOnce()

    suspend fun getDefault(): VendorEntity? = vendorDao.getDefault()

    suspend fun count(): Int = vendorDao.count()

    /** Insert or update a vendor. The first vendor automatically becomes default. */
    suspend fun save(vendor: VendorEntity): Long {
        return if (vendor.id == 0L) {
            val isFirst = vendorDao.count() == 0
            val id = vendorDao.insert(vendor.copy(isDefault = vendor.isDefault || isFirst))
            if (vendor.isDefault && !isFirst) {
                vendorDao.clearDefaults()
                vendorDao.setDefault(id)
            }
            id
        } else {
            if (vendor.isDefault) {
                vendorDao.clearDefaults()
            }
            vendorDao.update(vendor)
            vendor.id
        }
    }

    suspend fun setDefault(id: Long) {
        vendorDao.clearDefaults()
        vendorDao.setDefault(id)
    }

    suspend fun delete(vendor: VendorEntity) = vendorDao.delete(vendor)

    suspend fun restore(vendors: List<VendorEntity>) = vendorDao.insertAll(vendors)

    suspend fun clear() = vendorDao.deleteAll()
}
