package com.team3.libraryapp

import android.content.Context

object SessionManager {
    private const val PREF = "smart_library_session"

    fun saveUser(ctx: Context, memberId: Int, loginId: String, name: String, role: String) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putInt("member_id", memberId)
            .putString("login_id", loginId)
            .putString("name", name)
            .putString("role", role)
            .apply()
    }

    fun memberId(ctx: Context): Int = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("member_id", -1)
    fun name(ctx: Context): String = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("name", "") ?: ""
    fun role(ctx: Context): String = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("role", "USER") ?: "USER"

    fun clear(ctx: Context) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
