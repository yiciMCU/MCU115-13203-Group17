package com.example.endofterm

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class DBHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "EatTime.db"
        private const val DATABASE_VERSION = 4

        const val TABLE_MEMBER = "Member"
        const val COL_ID = "memberId"
        const val COL_EMAIL = "email"
        const val COL_PASSWORD = "password"
        const val COL_NAME = "memberName"
        const val COL_DATE = "registerDate"

        const val TABLE_FAVORITE = "FavoriteRestaurant"
        const val COL_FAVORITE_ID = "favoriteId"
        const val COL_FAVORITE_MEMBER_EMAIL = "memberEmail"
        const val COL_FAVORITE_PLACE_ID = "placeId"
        const val COL_FAVORITE_NAME = "restaurantName"
        const val COL_FAVORITE_ADDRESS = "address"

        const val TABLE_FEEDBACK = "UserFeedback"
        const val COL_FEEDBACK_ID = "feedbackId"
        const val COL_FEEDBACK_MEMBER_EMAIL = "memberEmail"
        const val COL_FEEDBACK_CONTENT = "content"
        const val COL_FEEDBACK_CREATED_AT = "createdAt"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
    CREATE TABLE $TABLE_MEMBER (
        $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
        $COL_EMAIL TEXT NOT NULL UNIQUE,
        $COL_PASSWORD TEXT NOT NULL,
        $COL_NAME TEXT NOT NULL,
        $COL_DATE TEXT NOT NULL
    )
""".trimIndent()

        db.execSQL(createTable)
        createFavoriteTable(db)
        createFeedbackTable(db)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 3) {
            createFavoriteTable(db)
        }

        if (oldVersion < 4) {
            createFeedbackTable(db)
        }
    }

    private fun createFavoriteTable(db: SQLiteDatabase) {
        db.execSQL(
            """
        CREATE TABLE IF NOT EXISTS $TABLE_FAVORITE (
            $COL_FAVORITE_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            $COL_FAVORITE_MEMBER_EMAIL TEXT NOT NULL,
            $COL_FAVORITE_PLACE_ID TEXT NOT NULL,
            $COL_FAVORITE_NAME TEXT NOT NULL,
            $COL_FAVORITE_ADDRESS TEXT NOT NULL,
            UNIQUE($COL_FAVORITE_MEMBER_EMAIL, $COL_FAVORITE_PLACE_ID)
        )
        """.trimIndent()
        )
    }
    fun insertMember(
        email: String,
        password: String,
        name: String,
        date: String
    ): Boolean {
        val db = writableDatabase

        val values = ContentValues().apply {
            put(COL_EMAIL, email)
            put(COL_PASSWORD, createPasswordHash(password))
            put(COL_NAME, name)
            put(COL_DATE, date)
        }

        val result = db.insert(TABLE_MEMBER, null, values)
        db.close()

        return result != -1L
    }

    fun checkMember(email: String, password: String): Boolean {
        val db = readableDatabase

        val cursor = db.query(
            TABLE_MEMBER,
            arrayOf(COL_PASSWORD),
            "$COL_EMAIL = ?",
            arrayOf(email),
            null,
            null,
            null
        )

        val savedHash =
            if (cursor.moveToFirst()) cursor.getString(0) else null

        cursor.close()
        db.close()

        return savedHash != null && verifyPassword(password, savedHash)
    }

    fun updatePassword(email: String, newPassword: String): Boolean {
        val db = writableDatabase

        val values = ContentValues().apply {
            put(COL_PASSWORD, createPasswordHash(newPassword))
        }

        val result = db.update(
            TABLE_MEMBER,
            values,
            "$COL_EMAIL = ?",
            arrayOf(email)
        )

        db.close()
        return result > 0
    }

    fun getMemberByEmail(email: String): Member? {
        val db = readableDatabase

        val cursor = db.query(
            TABLE_MEMBER,
            null,
            "$COL_EMAIL = ?",
            arrayOf(email),
            null,
            null,
            null
        )

        var member: Member? = null

        if (cursor.moveToFirst()) {
            member = Member(
                memberId = cursor.getInt(
                    cursor.getColumnIndexOrThrow(COL_ID)
                ),
                email = cursor.getString(
                    cursor.getColumnIndexOrThrow(COL_EMAIL)
                ),
                password = cursor.getString(
                    cursor.getColumnIndexOrThrow(COL_PASSWORD)
                ),
                memberName = cursor.getString(
                    cursor.getColumnIndexOrThrow(COL_NAME)
                ),
                registerDate = cursor.getString(
                    cursor.getColumnIndexOrThrow(COL_DATE)
                )
            )
        }

        cursor.close()
        db.close()

        return member
    }

    fun updateMember(member: Member): Boolean {
        val db = writableDatabase

        val values = ContentValues().apply {
            put(COL_EMAIL, member.email)
            put(COL_PASSWORD, member.password)
            put(COL_NAME, member.memberName)
            put(COL_DATE, member.registerDate)
        }

        val result = db.update(
            TABLE_MEMBER,
            values,
            "$COL_ID = ?",
            arrayOf(member.memberId.toString())
        )

        db.close()

        return result > 0
    }
    fun deleteMember(memberId: Int): Boolean {
        val db = writableDatabase

        val result = db.delete(
            TABLE_MEMBER,
            "$COL_ID = ?",
            arrayOf(memberId.toString())
        )

        db.close()

        return result > 0
    }

    fun isFavorite(memberEmail: String, placeId: String): Boolean {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_FAVORITE,
            arrayOf(COL_FAVORITE_ID),
            "$COL_FAVORITE_MEMBER_EMAIL = ? AND $COL_FAVORITE_PLACE_ID = ?",
            arrayOf(memberEmail, placeId),
            null,
            null,
            null
        )

        val found = cursor.moveToFirst()
        cursor.close()
        db.close()
        return found
    }

    fun addFavorite(
        memberEmail: String,
        placeId: String,
        restaurantName: String,
        address: String
    ): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_FAVORITE_MEMBER_EMAIL, memberEmail)
            put(COL_FAVORITE_PLACE_ID, placeId)
            put(COL_FAVORITE_NAME, restaurantName)
            put(COL_FAVORITE_ADDRESS, address)
        }

        val result = db.insertWithOnConflict(
            TABLE_FAVORITE,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )

        db.close()
        return result != -1L
    }

    fun removeFavorite(memberEmail: String, placeId: String): Boolean {
        val db = writableDatabase
        val result = db.delete(
            TABLE_FAVORITE,
            "$COL_FAVORITE_MEMBER_EMAIL = ? AND $COL_FAVORITE_PLACE_ID = ?",
            arrayOf(memberEmail, placeId)
        )

        db.close()
        return result > 0
    }

    fun getFavorites(memberEmail: String): List<FavoriteRestaurant> {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_FAVORITE,
            arrayOf(
                COL_FAVORITE_PLACE_ID,
                COL_FAVORITE_NAME,
                COL_FAVORITE_ADDRESS
            ),
            "$COL_FAVORITE_MEMBER_EMAIL = ?",
            arrayOf(memberEmail),
            null,
            null,
            "$COL_FAVORITE_ID DESC"
        )

        val favorites = mutableListOf<FavoriteRestaurant>()

        while (cursor.moveToNext()) {
            favorites.add(
                FavoriteRestaurant(
                    placeId = cursor.getString(
                        cursor.getColumnIndexOrThrow(COL_FAVORITE_PLACE_ID)
                    ),
                    restaurantName = cursor.getString(
                        cursor.getColumnIndexOrThrow(COL_FAVORITE_NAME)
                    ),
                    address = cursor.getString(
                        cursor.getColumnIndexOrThrow(COL_FAVORITE_ADDRESS)
                    )
                )
            )
        }

        cursor.close()
        db.close()
        return favorites
    }
    private fun createPasswordHash(password: String): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)

        val hash = derivePasswordHash(password, salt)

        return "v1:${Base64.encodeToString(salt, Base64.NO_WRAP)}:" +
                Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    private fun verifyPassword(password: String, savedHash: String): Boolean {
        val parts = savedHash.split(":")

        if (parts.size != 3 || parts[0] != "v1") {
            return false
        }

        return try {
            val salt = Base64.decode(parts[1], Base64.NO_WRAP)
            val expectedHash = Base64.decode(parts[2], Base64.NO_WRAP)
            val actualHash = derivePasswordHash(password, salt)

            MessageDigest.isEqual(expectedHash, actualHash)
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    private fun derivePasswordHash(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)

        return try {
            SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA1")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }
    private fun createFeedbackTable(db: SQLiteDatabase) {
        db.execSQL(
            """
        CREATE TABLE IF NOT EXISTS $TABLE_FEEDBACK (
            $COL_FEEDBACK_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            $COL_FEEDBACK_MEMBER_EMAIL TEXT NOT NULL,
            $COL_FEEDBACK_CONTENT TEXT NOT NULL,
            $COL_FEEDBACK_CREATED_AT INTEGER NOT NULL
        )
        """.trimIndent()
        )
    }
    fun addFeedback(
        memberEmail: String,
        content: String
    ): Boolean {
        val db = writableDatabase

        val values = ContentValues().apply {
            put(COL_FEEDBACK_MEMBER_EMAIL, memberEmail)
            put(COL_FEEDBACK_CONTENT, content)
            put(COL_FEEDBACK_CREATED_AT, System.currentTimeMillis())
        }

        val result = db.insert(TABLE_FEEDBACK, null, values)
        db.close()

        return result != -1L
    }
}
