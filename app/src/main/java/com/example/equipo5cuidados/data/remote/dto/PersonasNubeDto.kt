package com.example.equipo5cuidados.data.remote.dto

import com.google.gson.annotations.SerializedName

data class PersonaNubeDto(
    @SerializedName("id", alternate = ["ID"]) val id: Long,
    @SerializedName("nombre", alternate = ["NOMBRE"]) val nombre: String,
    @SerializedName("telefono", alternate = ["TELEFONO"]) val telefono: String,
    @SerializedName("foto_uri", alternate = ["fotoUri", "fotouri"]) val fotoUri: String?,
    @SerializedName("es_cuidador", alternate = ["esCuidador", "escuidador"]) val esCuidador: Int,
    @SerializedName("rol_cuidador", alternate = ["rolCuidador", "rolcuidador"]) val rolCuidador: String?,
    @SerializedName("pin_hash", alternate = ["pinHash", "pinhash"]) val pinHash: String?,
    @SerializedName("cuidador_activo", alternate = ["cuidadorActivo", "cuidadoractivo"]) val cuidadorActivo: Int,
    @SerializedName("es_persona_cuidada", alternate = ["esPersonaCuidada", "espersonacuidada"]) val esPersonaCuidada: Int,
    @SerializedName("color_perfil", alternate = ["colorPerfil", "colorperfil"]) val colorPerfil: String?,
    @SerializedName("notas", alternate = ["NOTAS"]) val notas: String?,
    @SerializedName("consentimiento_registrado", alternate = ["consentimientoRegistrado", "consentimientoregistrado"]) val consentimientoRegistrado: Int,
    @SerializedName("cuidado_por_ids", alternate = ["cuidadoPorIds", "cuidadoporids"]) val cuidadoPorIds: String
)

data class ContactoNubeDto(
    @SerializedName("id", alternate = ["ID"]) val id: Long,
    @SerializedName("persona_cuidada_id", alternate = ["personaCuidadaId", "personacuidadaid"]) val personaCuidadaId: Long,
    @SerializedName("nombre", alternate = ["NOMBRE"]) val nombre: String,
    @SerializedName("telefono", alternate = ["TELEFONO"]) val telefono: String,
    @SerializedName("parentesco", alternate = ["PARENTESCO"]) val parentesco: String,
    @SerializedName("es_principal", alternate = ["esPrincipal", "esprincipal"]) val esPrincipal: Int
)
