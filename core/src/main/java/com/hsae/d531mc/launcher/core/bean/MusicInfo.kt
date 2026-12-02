package com.hsae.d531mc.launcher.core.bean
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.graphics.Bitmap
import android.util.Log
class MusicInfo : Cloneable {
    var strSource: String? = null
    var name: String? = null
    var artist: String? = null
    var album: String? = null
    var albumBitmap: Bitmap? = null

    override fun equals(other: Any?): Boolean {
        if (other == null) {
            LogUtils.w(TAG, "equals(...) -> Object == null!")
            return false
        }
        if (other !is MusicInfo) {
            LogUtils.w(TAG, "equals(...) -> It's not MusicInfo Object!")
            return false
        }
        return try {
            if (other.name != null) {
                if (other.name != this.name) return false
            } else if (this.name != null) {
                return false
            }
            if (other.artist != null) {
                if (other.artist != this.artist) return false
            } else if (this.artist != null) {
                return false
            }
            if (other.album != null) {
                if (other.album != this.album) return false
            } else if (this.album != null) {
                return false
            }
            if (other.albumBitmap != null && this.albumBitmap != null) {
                if (other.albumBitmap!!.byteCount != this.albumBitmap!!.byteCount) {
                    LogUtils.d(TAG, "Bitmap byte count no equals!")
                    return false
                }
            } else if (other.albumBitmap != null || this.albumBitmap != null) {
                return false
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "equals error", e)
            false
        }
    }

    override fun hashCode(): Int = super.hashCode()

    @Throws(CloneNotSupportedException::class)
    public override fun clone(): MusicInfo = super.clone() as MusicInfo

    companion object {
        private const val TAG = "MusicInfo"
    }
}
