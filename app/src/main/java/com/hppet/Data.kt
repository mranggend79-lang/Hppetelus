package com.hppet.elus

class DataBaterai(val persen: Int, val mengisi: Boolean, val penuh: Boolean, val terhubung: Boolean, val suhuC: Float?)
class DataRam(val totalByte: Long, val sisaByte: Long)
class DataSuhu(val cpuC: Float?, val gpuC: Float?, val statusTermal: String?, val bateraiC: Float?)
