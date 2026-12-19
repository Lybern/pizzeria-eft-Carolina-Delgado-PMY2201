package com.example.pizzeriaeft.provider

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.net.Uri
import android.util.Log
import com.example.pizzeriaeft.repository.PedidoRepositoryLocal

/**
 * Content Provider que expone los pedidos de PizzeriaApp a aplicaciones externas autorizadas
 * bajo `content://com.example.pizzeriaeft.provider/pedidos`, protegido con permisos explícitos
 * `READ_PEDIDOS` y `WRITE_PEDIDOS`.
 */
class PedidosContentProvider : ContentProvider() {

    private lateinit var dbHelper: PedidosDatabaseHelper

    companion object {
        private const val TAG = "PedidosProvider"
        private const val CODE_PEDIDOS = 100
        private const val CODE_PEDIDO_ID = 101

        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(PedidosContract.AUTHORITY, PedidosContract.PATH_PEDIDOS, CODE_PEDIDOS)
            addURI(PedidosContract.AUTHORITY, "${PedidosContract.PATH_PEDIDOS}/#", CODE_PEDIDO_ID)
        }
    }

    override fun onCreate(): Boolean {
        val ctx = context ?: return false
        dbHelper = PedidosDatabaseHelper(ctx)
        val existentes = dbHelper.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM ${PedidosContract.PedidoEntry.TABLE_NAME}",
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
        if (existentes == 0) {
            dbHelper.sincronizarDesdeLista(PedidoRepositoryLocal.obtenerTodos())
        }
        Log.d(TAG, "PedidosContentProvider inicializado en ${PedidosContract.CONTENT_URI}")
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val db = dbHelper.readableDatabase
        val cursor = when (uriMatcher.match(uri)) {
            CODE_PEDIDOS -> db.query(
                PedidosContract.PedidoEntry.TABLE_NAME,
                projection,
                selection,
                selectionArgs,
                null,
                null,
                sortOrder
            )

            CODE_PEDIDO_ID -> {
                val id = ContentUris.parseId(uri).toString()
                db.query(
                    PedidosContract.PedidoEntry.TABLE_NAME,
                    projection,
                    "${PedidosContract.PedidoEntry.COLUMN_ID} = ?",
                    arrayOf(id),
                    null,
                    null,
                    sortOrder
                )
            }

            else -> throw IllegalArgumentException("URI desconocida para query: $uri")
        }
        cursor.setNotificationUri(context?.contentResolver, uri)
        Log.d(TAG, "query($uri) -> ${cursor.count} registro(s)")
        return cursor
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        if (uriMatcher.match(uri) != CODE_PEDIDOS) {
            throw IllegalArgumentException("URI no soportada para insert: $uri")
        }
        val db = dbHelper.writableDatabase
        val id = db.insert(PedidosContract.PedidoEntry.TABLE_NAME, null, values)
        if (id == -1L) return null

        val nuevaUri = ContentUris.withAppendedId(PedidosContract.CONTENT_URI, id)
        context?.contentResolver?.notifyChange(nuevaUri, null)
        Log.d(TAG, "insert -> $nuevaUri")
        return nuevaUri
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        val db = dbHelper.writableDatabase
        val filas = when (uriMatcher.match(uri)) {
            CODE_PEDIDOS -> db.update(
                PedidosContract.PedidoEntry.TABLE_NAME,
                values,
                selection,
                selectionArgs
            )

            CODE_PEDIDO_ID -> {
                val id = ContentUris.parseId(uri).toString()
                db.update(
                    PedidosContract.PedidoEntry.TABLE_NAME,
                    values,
                    "${PedidosContract.PedidoEntry.COLUMN_ID} = ?",
                    arrayOf(id)
                )
            }

            else -> throw IllegalArgumentException("URI no soportada para update: $uri")
        }
        if (filas > 0) {
            context?.contentResolver?.notifyChange(uri, null)
        }
        Log.d(TAG, "update($uri) -> $filas fila(s)")
        return filas
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        val db = dbHelper.writableDatabase
        val filas = when (uriMatcher.match(uri)) {
            CODE_PEDIDOS -> db.delete(
                PedidosContract.PedidoEntry.TABLE_NAME,
                selection,
                selectionArgs
            )

            CODE_PEDIDO_ID -> {
                val id = ContentUris.parseId(uri).toString()
                db.delete(
                    PedidosContract.PedidoEntry.TABLE_NAME,
                    "${PedidosContract.PedidoEntry.COLUMN_ID} = ?",
                    arrayOf(id)
                )
            }

            else -> throw IllegalArgumentException("URI no soportada para delete: $uri")
        }
        if (filas > 0) {
            context?.contentResolver?.notifyChange(uri, null)
        }
        Log.d(TAG, "delete($uri) -> $filas fila(s)")
        return filas
    }

    override fun getType(uri: Uri): String = when (uriMatcher.match(uri)) {
        CODE_PEDIDOS -> PedidosContract.CONTENT_TYPE
        CODE_PEDIDO_ID -> PedidosContract.CONTENT_ITEM_TYPE
        else -> throw IllegalArgumentException("URI desconocida para getType: $uri")
    }
}
