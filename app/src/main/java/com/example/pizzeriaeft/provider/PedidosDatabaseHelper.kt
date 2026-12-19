package com.example.pizzeriaeft.provider

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.pizzeriaeft.model.Pedido
import com.example.pizzeriaeft.util.clp

/**
 * Base de datos SQLite local que respalda a [PedidosContentProvider].
 * Permite persistir y exportar el listado actualizado de pedidos hacia aplicaciones externas
 * autorizadas o consultas mediante `ContentResolver`.
 */
class PedidosDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    override fun onCreate(db: SQLiteDatabase) {
        val crearTabla = """
            CREATE TABLE ${PedidosContract.PedidoEntry.TABLE_NAME} (
                ${PedidosContract.PedidoEntry.COLUMN_ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${PedidosContract.PedidoEntry.COLUMN_PEDIDO_ID} TEXT NOT NULL UNIQUE,
                ${PedidosContract.PedidoEntry.COLUMN_CODIGO} TEXT NOT NULL,
                ${PedidosContract.PedidoEntry.COLUMN_CLIENTE_NOMBRE} TEXT NOT NULL,
                ${PedidosContract.PedidoEntry.COLUMN_CLIENTE_CORREO} TEXT NOT NULL,
                ${PedidosContract.PedidoEntry.COLUMN_ITEMS_DETALLE} TEXT NOT NULL,
                ${PedidosContract.PedidoEntry.COLUMN_MODALIDAD} TEXT NOT NULL,
                ${PedidosContract.PedidoEntry.COLUMN_ESTADO} TEXT NOT NULL,
                ${PedidosContract.PedidoEntry.COLUMN_REPARTIDOR} TEXT NOT NULL,
                ${PedidosContract.PedidoEntry.COLUMN_DIRECCION} TEXT NOT NULL,
                ${PedidosContract.PedidoEntry.COLUMN_TOTAL} INTEGER NOT NULL
            )
        """.trimIndent()
        db.execSQL(crearTabla)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS ${PedidosContract.PedidoEntry.TABLE_NAME}")
        onCreate(db)
    }

    /**
     * Sincroniza atómicamente (en transacción SQLite) la lista vigente de pedidos del dominio.
     */
    fun sincronizarDesdeLista(pedidos: List<Pedido>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(PedidosContract.PedidoEntry.TABLE_NAME, null, null)
            pedidos.forEach { pedido ->
                db.insert(PedidosContract.PedidoEntry.TABLE_NAME, null, aContentValues(pedido))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        const val DATABASE_NAME = "pizzeria_pedidos.db"
        const val DATABASE_VERSION = 1

        fun aContentValues(pedido: Pedido): ContentValues = ContentValues().apply {
            put(PedidosContract.PedidoEntry.COLUMN_PEDIDO_ID, pedido.id)
            put(PedidosContract.PedidoEntry.COLUMN_CODIGO, pedido.codigoCorto)
            put(PedidosContract.PedidoEntry.COLUMN_CLIENTE_NOMBRE, pedido.cliente.nombre)
            put(PedidosContract.PedidoEntry.COLUMN_CLIENTE_CORREO, pedido.cliente.correo)
            put(
                PedidosContract.PedidoEntry.COLUMN_ITEMS_DETALLE,
                pedido.items.joinToString("; ") { it.resumenLinea() }
            )
            put(PedidosContract.PedidoEntry.COLUMN_MODALIDAD, pedido.modalidadEntrega.etiqueta)
            put(PedidosContract.PedidoEntry.COLUMN_ESTADO, pedido.estado.etiqueta)
            put(
                PedidosContract.PedidoEntry.COLUMN_REPARTIDOR,
                pedido.repartidor?.nombre ?: "Sin asignar"
            )
            put(PedidosContract.PedidoEntry.COLUMN_DIRECCION, pedido.direccionEntrega)
            put(PedidosContract.PedidoEntry.COLUMN_TOTAL, pedido.total)
        }

        /**
         * Ejecuta una consulta real sobre [PedidosContentProvider] mediante `ContentResolver`
         * y construye un reporte legible listo para mostrar o compartir.
         */
        fun exportarDesdeContentProvider(context: Context): Pair<Int, String> {
            val proyeccion = arrayOf(
                PedidosContract.PedidoEntry.COLUMN_CODIGO,
                PedidosContract.PedidoEntry.COLUMN_CLIENTE_NOMBRE,
                PedidosContract.PedidoEntry.COLUMN_MODALIDAD,
                PedidosContract.PedidoEntry.COLUMN_ESTADO,
                PedidosContract.PedidoEntry.COLUMN_REPARTIDOR,
                PedidosContract.PedidoEntry.COLUMN_TOTAL,
                PedidosContract.PedidoEntry.COLUMN_ITEMS_DETALLE
            )

            val lineas = mutableListOf<String>()
            val cursor = context.contentResolver.query(
                PedidosContract.CONTENT_URI,
                proyeccion,
                null,
                null,
                "${PedidosContract.PedidoEntry.COLUMN_ID} DESC"
            )

            cursor?.use { c ->
                val idxCodigo = c.getColumnIndexOrThrow(PedidosContract.PedidoEntry.COLUMN_CODIGO)
                val idxCliente = c.getColumnIndexOrThrow(PedidosContract.PedidoEntry.COLUMN_CLIENTE_NOMBRE)
                val idxModalidad = c.getColumnIndexOrThrow(PedidosContract.PedidoEntry.COLUMN_MODALIDAD)
                val idxEstado = c.getColumnIndexOrThrow(PedidosContract.PedidoEntry.COLUMN_ESTADO)
                val idxRep = c.getColumnIndexOrThrow(PedidosContract.PedidoEntry.COLUMN_REPARTIDOR)
                val idxTotal = c.getColumnIndexOrThrow(PedidosContract.PedidoEntry.COLUMN_TOTAL)
                val idxItems = c.getColumnIndexOrThrow(PedidosContract.PedidoEntry.COLUMN_ITEMS_DETALLE)

                while (c.moveToNext()) {
                    val codigo = c.getString(idxCodigo)
                    val cliente = c.getString(idxCliente)
                    val modalidad = c.getString(idxModalidad)
                    val estado = c.getString(idxEstado)
                    val rep = c.getString(idxRep)
                    val total = c.getInt(idxTotal)
                    val items = c.getString(idxItems)
                    lineas += "#$codigo | $cliente | $modalidad | $estado | Rep: $rep | ${total.clp()} | $items"
                }
            }

            val texto = if (lineas.isEmpty()) {
                "No existen pedidos registrados en ${PedidosContract.CONTENT_URI}."
            } else {
                buildString {
                    appendLine("Exportación ContentProvider (${PedidosContract.CONTENT_URI})")
                    appendLine("Total registros SQLite: ${lineas.size}")
                    appendLine("---")
                    lineas.forEach { appendLine(it) }
                }
            }
            return Pair(lineas.size, texto)
        }
    }
}
