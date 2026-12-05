package com.milkmate.app.data.backup

import com.milkmate.app.data.local.entity.MilkEntryEntity
import com.milkmate.app.data.local.entity.NoMilkDayEntity
import com.milkmate.app.data.local.entity.PaymentEntity
import com.milkmate.app.data.local.entity.RateHistoryEntity
import com.milkmate.app.data.local.entity.ReminderHistoryEntity
import com.milkmate.app.data.local.entity.ShareHistoryEntity
import com.milkmate.app.data.local.entity.VendorEntity
import com.milkmate.app.data.local.entity.WhatsAppRecipientEntity
import org.json.JSONArray
import org.json.JSONObject

/** Container for a full JSON backup. */
data class BackupData(
    val version: Int,
    val exportedAt: Long,
    val vendors: List<VendorEntity>,
    val entries: List<MilkEntryEntity>,
    val payments: List<PaymentEntity>,
    val reminders: List<ReminderHistoryEntity>,
    val recipients: List<WhatsAppRecipientEntity>,
    val shares: List<ShareHistoryEntity>,
    val rateHistory: List<RateHistoryEntity>,
    val noMilkDays: List<NoMilkDayEntity>
)

/**
 * Serializable JSON backup. Uses only org.json (bundled with Android) so the
 * backup format has zero external dependencies and is human readable.
 */
object JsonBackup {

    const val VERSION = 1

    fun toJson(data: BackupData): String {
        val root = JSONObject()
        root.put("app", "MilkMate")
        root.put("version", data.version)
        root.put("exportedAt", data.exportedAt)

        root.put("vendors", JSONArray().apply {
            data.vendors.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id); put("name", v.name); put("mobileNumber", v.mobileNumber)
                    put("whatsappNumber", v.whatsappNumber); put("milkType", v.milkType)
                    put("pricePerBag", v.pricePerBag); put("paymentCycleDays", v.paymentCycleDays)
                    put("billingStartDate", v.billingStartDate); put("notes", v.notes)
                    put("isDefault", v.isDefault); put("isActive", v.isActive); put("createdAt", v.createdAt)
                })
            }
        })

        root.put("entries", JSONArray().apply {
            data.entries.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("vendorId", e.vendorId); put("date", e.date)
                    put("bags", e.bags); put("pricePerBag", e.pricePerBag); put("totalAmount", e.totalAmount)
                    put("milkType", e.milkType); put("deliveryTime", e.deliveryTime); put("notes", e.notes)
                    put("createdAt", e.createdAt); put("updatedAt", e.updatedAt)
                })
            }
        })

        root.put("payments", JSONArray().apply {
            data.payments.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id); put("vendorId", p.vendorId); put("amount", p.amount)
                    put("paymentDate", p.paymentDate); put("method", p.method)
                    put("billingStart", p.billingStart); put("billingEnd", p.billingEnd)
                    put("reference", p.reference); put("notes", p.notes); put("createdAt", p.createdAt)
                })
            }
        })

        root.put("reminders", JSONArray().apply {
            data.reminders.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("type", r.type); put("vendorId", r.vendorId)
                    put("title", r.title); put("message", r.message); put("amount", r.amount)
                    put("billingStart", r.billingStart); put("billingEnd", r.billingEnd)
                    put("dedupeKey", r.dedupeKey); put("seen", r.seen); put("createdAt", r.createdAt)
                })
            }
        })

        root.put("recipients", JSONArray().apply {
            data.recipients.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("name", r.name); put("number", r.number)
                    put("isDefault", r.isDefault); put("createdAt", r.createdAt)
                })
            }
        })

        root.put("shares", JSONArray().apply {
            data.shares.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("recipientName", s.recipientName); put("recipientNumber", s.recipientNumber)
                    put("vendorName", s.vendorName); put("message", s.message); put("amount", s.amount)
                    put("sharedAt", s.sharedAt)
                })
            }
        })

        root.put("rateHistory", JSONArray().apply {
            data.rateHistory.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("vendorId", r.vendorId); put("milkType", r.milkType)
                    put("pricePerBag", r.pricePerBag); put("effectiveFrom", r.effectiveFrom); put("createdAt", r.createdAt)
                })
            }
        })

        root.put("noMilkDays", JSONArray().apply {
            data.noMilkDays.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id); put("date", n.date); put("note", n.note); put("createdAt", n.createdAt)
                })
            }
        })

        return root.toString(2)
    }

    fun parse(json: String): BackupData {
        val root = JSONObject(json)

        val vendors = root.optJSONArray("vendors").objects { o ->
            VendorEntity(
                id = o.optLong("id"), name = o.optString("name"),
                mobileNumber = o.optString("mobileNumber"), whatsappNumber = o.optString("whatsappNumber"),
                milkType = o.optString("milkType", "Cow"), pricePerBag = o.optDouble("pricePerBag", 0.0),
                paymentCycleDays = o.optInt("paymentCycleDays", 10),
                billingStartDate = o.optLong("billingStartDate"), notes = o.optString("notes"),
                isDefault = o.optBoolean("isDefault"), isActive = o.optBoolean("isActive", true),
                createdAt = o.optLong("createdAt")
            )
        }

        val entries = root.optJSONArray("entries").objects { o ->
            MilkEntryEntity(
                id = o.optLong("id"),
                vendorId = if (o.isNull("vendorId")) null else o.optLong("vendorId"),
                date = o.optLong("date"), bags = o.optDouble("bags", 0.0),
                pricePerBag = o.optDouble("pricePerBag", 0.0), totalAmount = o.optDouble("totalAmount", 0.0),
                milkType = o.optString("milkType", "Cow"), deliveryTime = o.optString("deliveryTime", "Morning"),
                notes = o.optString("notes"), createdAt = o.optLong("createdAt"), updatedAt = o.optLong("updatedAt")
            )
        }

        val payments = root.optJSONArray("payments").objects { o ->
            PaymentEntity(
                id = o.optLong("id"),
                vendorId = if (o.isNull("vendorId")) null else o.optLong("vendorId"),
                amount = o.optDouble("amount", 0.0), paymentDate = o.optLong("paymentDate"),
                method = o.optString("method", "Cash"), billingStart = o.optLong("billingStart"),
                billingEnd = o.optLong("billingEnd"), reference = o.optString("reference"),
                notes = o.optString("notes"), createdAt = o.optLong("createdAt")
            )
        }

        val reminders = root.optJSONArray("reminders").objects { o ->
            ReminderHistoryEntity(
                id = o.optLong("id"), type = o.optString("type"),
                vendorId = if (o.isNull("vendorId")) null else o.optLong("vendorId"),
                title = o.optString("title"), message = o.optString("message"),
                amount = o.optDouble("amount", 0.0), billingStart = o.optLong("billingStart"),
                billingEnd = o.optLong("billingEnd"), dedupeKey = o.optString("dedupeKey"),
                seen = o.optBoolean("seen"), createdAt = o.optLong("createdAt")
            )
        }

        val recipients = root.optJSONArray("recipients").objects { o ->
            WhatsAppRecipientEntity(
                id = o.optLong("id"), name = o.optString("name"), number = o.optString("number"),
                isDefault = o.optBoolean("isDefault"), createdAt = o.optLong("createdAt")
            )
        }

        val shares = root.optJSONArray("shares").objects { o ->
            ShareHistoryEntity(
                id = o.optLong("id"), recipientName = o.optString("recipientName"),
                recipientNumber = o.optString("recipientNumber"), vendorName = o.optString("vendorName"),
                message = o.optString("message"), amount = o.optDouble("amount", 0.0),
                sharedAt = o.optLong("sharedAt")
            )
        }

        val rateHistory = root.optJSONArray("rateHistory").objects { o ->
            RateHistoryEntity(
                id = o.optLong("id"),
                vendorId = if (o.isNull("vendorId")) null else o.optLong("vendorId"),
                milkType = o.optString("milkType", "Cow"), pricePerBag = o.optDouble("pricePerBag", 0.0),
                effectiveFrom = o.optLong("effectiveFrom"), createdAt = o.optLong("createdAt")
            )
        }

        val noMilkDays = root.optJSONArray("noMilkDays").objects { o ->
            NoMilkDayEntity(
                id = o.optLong("id"), date = o.optLong("date"),
                note = o.optString("note"), createdAt = o.optLong("createdAt")
            )
        }

        return BackupData(
            version = root.optInt("version", VERSION),
            exportedAt = root.optLong("exportedAt"),
            vendors = vendors, entries = entries, payments = payments, reminders = reminders,
            recipients = recipients, shares = shares, rateHistory = rateHistory, noMilkDays = noMilkDays
        )
    }

    private fun <T> JSONArray?.objects(map: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val list = ArrayList<T>(length())
        for (i in 0 until length()) list.add(map(getJSONObject(i)))
        return list
    }
}
