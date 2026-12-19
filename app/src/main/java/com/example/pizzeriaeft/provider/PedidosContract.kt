package com.example.pizzeriaeft.provider

import android.content.ContentResolver
import android.net.Uri
import android.provider.BaseColumns

/**
 * Contrato oficial de URI, tipos MIME y esquema SQLite para [PedidosContentProvider].
 *
 * Expone los pedidos de la pizzería en `content://com.example.pizzeriaeft.provider/pedidos`
 * bajo permisos personalizados de lectura y escritura definidos en `AndroidManifest.xml`.
 */
object PedidosContract {
    const val AUTHORITY = "com.example.pizzeriaeft.provider"
    const val PATH_PEDIDOS = "pedidos"

    val BASE_CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY")
    val CONTENT_URI: Uri = BASE_CONTENT_URI.buildUpon().appendPath(PATH_PEDIDOS).build()

    const val CONTENT_TYPE =
        "${ContentResolver.CURSOR_DIR_BASE_TYPE}/vnd.$AUTHORITY.$PATH_PEDIDOS"
    const val CONTENT_ITEM_TYPE =
        "${ContentResolver.CURSOR_ITEM_BASE_TYPE}/vnd.$AUTHORITY.$PATH_PEDIDOS"

    object PedidoEntry : BaseColumns {
        const val TABLE_NAME = "pedidos_pizzeria"
        const val COLUMN_ID = BaseColumns._ID
        const val COLUMN_PEDIDO_ID = "pedido_id"
        const val COLUMN_CODIGO = "codigo"
        const val COLUMN_CLIENTE_NOMBRE = "cliente_nombre"
        const val COLUMN_CLIENTE_CORREO = "cliente_correo"
        const val COLUMN_ITEMS_DETALLE = "items_detalle"
        const val COLUMN_MODALIDAD = "modalidad"
        const val COLUMN_ESTADO = "estado"
        const val COLUMN_REPARTIDOR = "repartidor_nombre"
        const val COLUMN_DIRECCION = "direccion"
        const val COLUMN_TOTAL = "total"
    }
}
