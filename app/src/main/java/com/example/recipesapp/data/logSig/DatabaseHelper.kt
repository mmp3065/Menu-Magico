package com.example.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.recipesapp.data.db.entity.Comment

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "UserDatabase.db"
        private const val DATABASE_VERSION = 4  // Subido a 4

        // Tabla usuarios
        private const val TABLE_NAME = "data"
        private const val COLUMN_ID = "id"
        private const val COLUMN_USERNAME = "username"
        private const val COLUMN_PASSWORD = "password"
        private const val COLUMN_EMAIL = "email"
        private const val COLUMN_PROFILE_PIC = "profile_pic"
        private const val COLUMN_PREFERENCES = "preferences"
        private const val COLUMN_FAVORITES = "favorites"

        // Tabla comentarios
        private const val TABLE_COMMENTS = "comments"
        private const val COLUMN_COMMENT_ID = "comment_id"
        private const val COLUMN_COMMENT_RECIPE_ID = "recipe_id"
        private const val COLUMN_COMMENT_USERNAME = "username"
        private const val COLUMN_COMMENT_TEXT = "comment_text"
        private const val COLUMN_COMMENT_DATE = "comment_date"
    }

    override fun onCreate(db: SQLiteDatabase?) {
        val createUserTable = (
                "CREATE TABLE $TABLE_NAME (" +
                        "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "$COLUMN_USERNAME TEXT, " +
                        "$COLUMN_PASSWORD TEXT, " +
                        "$COLUMN_EMAIL TEXT, " +
                        "$COLUMN_PROFILE_PIC TEXT, " +
                        "$COLUMN_PREFERENCES TEXT, " +
                        "$COLUMN_FAVORITES TEXT)"
                )
        db?.execSQL(createUserTable)

        val createCommentsTable = """
            CREATE TABLE $TABLE_COMMENTS (
                $COLUMN_COMMENT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_COMMENT_RECIPE_ID TEXT,
                $COLUMN_COMMENT_USERNAME TEXT,
                $COLUMN_COMMENT_TEXT TEXT,
                $COLUMN_COMMENT_DATE TEXT DEFAULT CURRENT_TIMESTAMP
            )
        """.trimIndent()
        db?.execSQL(createCommentsTable)
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) {
            db?.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COLUMN_PREFERENCES TEXT DEFAULT ''")
            db?.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COLUMN_FAVORITES TEXT DEFAULT ''")
        }
        if (oldVersion < 4) {
            val createCommentsTable = """
                CREATE TABLE $TABLE_COMMENTS (
                    $COLUMN_COMMENT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COLUMN_COMMENT_RECIPE_ID TEXT,
                    $COLUMN_COMMENT_USERNAME TEXT,
                    $COLUMN_COMMENT_TEXT TEXT,
                    $COLUMN_COMMENT_DATE TEXT DEFAULT CURRENT_TIMESTAMP
                )
            """.trimIndent()
            db?.execSQL(createCommentsTable)
        }
    }

    fun insertUser(
        username: String,
        password: String,
        email: String,
        profilePic: String,
        preferences: String = "",
        favorites: String = ""
    ): Long {
        val values = ContentValues().apply {
            put(COLUMN_USERNAME, username)
            put(COLUMN_PASSWORD, password)
            put(COLUMN_EMAIL, email)
            put(COLUMN_PROFILE_PIC, profilePic)
            put(COLUMN_PREFERENCES, preferences)
            put(COLUMN_FAVORITES, favorites)
        }
        val db = writableDatabase
        return db.insert(TABLE_NAME, null, values)
    }

    @Suppress("Range")
    fun getUserDetails(username: String): Map<String, String> {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_NAME,
            arrayOf(COLUMN_USERNAME, COLUMN_EMAIL, COLUMN_PROFILE_PIC, COLUMN_PREFERENCES, COLUMN_FAVORITES),
            "$COLUMN_USERNAME = ?",
            arrayOf(username),
            null, null, null
        )

        val userDetails = mutableMapOf<String, String>()
        if (cursor.moveToFirst()) {
            userDetails["username"] = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_USERNAME))
            userDetails["email"] = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EMAIL))
            userDetails["profile_pic"] = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PROFILE_PIC)) ?: ""
            userDetails["preferences"] = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PREFERENCES)) ?: ""
            userDetails["favorites"] = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_FAVORITES)) ?: ""
        }
        cursor.close()
        return userDetails
    }

    fun updateUserFields(
        username: String,
        profilePic: String,
        preferences: String,
        favorites: String
    ): Int {
        val db = writableDatabase
        val contentValues = ContentValues().apply {
            put(COLUMN_PROFILE_PIC, profilePic)
            put(COLUMN_PREFERENCES, preferences)
            put(COLUMN_FAVORITES, favorites)
        }
        return db.update(TABLE_NAME, contentValues, "$COLUMN_USERNAME = ?", arrayOf(username))
    }

    fun readUser(username: String, password: String): Boolean {
        val db = readableDatabase
        val selection = "$COLUMN_USERNAME = ? AND $COLUMN_PASSWORD = ?"
        val cursor =
            db.query(TABLE_NAME, null, selection, arrayOf(username, password), null, null, null)
        val userExists = cursor.moveToFirst()
        cursor.close()
        return userExists
    }

    // --- MÉTODOS NUEVOS PARA COMENTARIOS ---

    fun addComment(recipeId: String, username: String, commentText: String): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_COMMENT_RECIPE_ID, recipeId)
            put(COLUMN_COMMENT_USERNAME, username)
            put(COLUMN_COMMENT_TEXT, commentText)
        }
        return db.insert(TABLE_COMMENTS, null, values)
    }

    fun getCommentsForRecipe(recipeId: String): List<Comment> {
        val comments = mutableListOf<Comment>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_COMMENTS,
            null,
            "$COLUMN_COMMENT_RECIPE_ID = ?",
            arrayOf(recipeId),
            null,
            null,
            "$COLUMN_COMMENT_DATE DESC"
        )
        while (cursor.moveToNext()) {
            val id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_ID))
            val username = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_USERNAME))
            val commentText = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_TEXT))
            val date = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_DATE))
            comments.add(Comment(id, recipeId, username, commentText, date))
        }
        cursor.close()
        return comments
    }
}
