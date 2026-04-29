package io.github.muntashirakon.AppManager.main

import android.annotation.SuppressLint
import android.content.pm.ApplicationInfo
import android.os.Parcel
import android.os.Parcelable

data class AppInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystem: Boolean,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val apkDir: String,
    val dataDir: String,
    val appSize: Long,
    val cacheSize: Long,
    val dataSize: Long,
    val uid: Int,
//    val userId: Int,
    val flags: Int,
    val blocked: Boolean = false,
    val frozen: Boolean = false,
    val abiType: String,
    val minSdk: Int,
    val targetSdk: Int?
) : Parcelable {

    // 👇 构造器：从 Parcel 读取
    constructor(parcel: Parcel) : this(
        parcel.readString()!!,
        parcel.readString()!!,
        parcel.readString()!!,
        parcel.readLong(),
        parcel.readByte() != 0.toByte(),
        parcel.readLong(),
        parcel.readLong(),
        parcel.readString()!!,
        parcel.readString()!!,
        parcel.readLong(),
        parcel.readLong(),
        parcel.readLong(),
        parcel.readInt(),
        parcel.readInt(),
        parcel.readByte() != 0.toByte(),
        parcel.readByte() != 0.toByte(),
        parcel.readString()!!,
        parcel.readInt(),
        parcel.readValue(Int::class.java.classLoader) as Int?
    )

    // 👇 必须实现的方法 1
    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(packageName)
        parcel.writeString(appName)
        parcel.writeString(versionName)
        parcel.writeLong(versionCode)
        parcel.writeByte(if (isSystem) 1 else 0)
        parcel.writeLong(firstInstallTime)
        parcel.writeLong(lastUpdateTime)
        parcel.writeString(apkDir)
        parcel.writeString(dataDir)
        parcel.writeLong(appSize)
        parcel.writeLong(cacheSize)
        parcel.writeLong(dataSize)
        parcel.writeInt(uid)
        parcel.writeInt(flags)
        parcel.writeByte(if (blocked) 1 else 0)
        parcel.writeByte(if (frozen) 1 else 0)
        parcel.writeString(abiType)
        parcel.writeInt(minSdk)
        parcel.writeValue(targetSdk)
    }

    override fun describeContents(): Int {
        return 0
    }

    companion object CREATOR : Parcelable.Creator<AppInfo> {
        override fun createFromParcel(parcel: Parcel): AppInfo {
            return AppInfo(parcel)
        }

        override fun newArray(size: Int): Array<AppInfo?> {
            return arrayOfNulls(size)
        }

        @SuppressLint("DiscouragedPrivateApi")
        fun getPrimaryCpuAbi(appInfo: ApplicationInfo): String {
            return try {
                val field = ApplicationInfo::class.java.getDeclaredField("primaryCpuAbi")
                field.isAccessible = true
                val abi = field.get(appInfo) as? String
                when {
                    abi.isNullOrBlank() -> "无原生库"
                    else -> abi
                }
            } catch (e: Exception) {
                e.printStackTrace()
                "未知"
            }
        }
    }

}