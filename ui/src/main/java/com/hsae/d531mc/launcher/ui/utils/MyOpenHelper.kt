package com.hsae.d531mc.launcher.ui.utils
import com.hsae.d531mc.launcher.core.AppState
import com.hsae.d531mc.launcher.core.event.HomeIconSelectedEvent
import com.hsae.d531mc.launcher.core.utils.LogUtils
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

import com.hsae.d531mc.launcher.ui.R
import de.greenrobot.event.EventBus

class MyOpenHelper private constructor(
    context: Context, name: String?, factory: SQLiteDatabase.CursorFactory?, version: Int
) : SQLiteOpenHelper(context, name, factory, version) {

    private val mContext: Context? = context
    private val sharedHelper: SharedHelper = SharedHelper(context)

    @Synchronized
    override fun onCreate(db: SQLiteDatabase) {
        LogUtils.d(TAG, "onCreate: ")
        db.execSQL(CREATE_FIRST_BOOK_DEFAULT)
        db.execSQL(CREATE_FIRST_BOOK_DRIVER_ONE)
        db.execSQL(CREATE_FIRST_BOOK_DRIVER_TWO)
        db.execSQL(CREATE_SECOND_BOOK_DEFAULT)
        db.execSQL(CREATE_SECOND_BOOK_DRIVER_ONE)
        db.execSQL(CREATE_SECOND_BOOK_DRIVER_TWO)
        db.execSQL(CREATE_THIEF_BOOK_DEFAULT)
        db.execSQL(CREATE_THIEF_BOOK_DRIVER_ONE)
        db.execSQL(CREATE_THIEF_BOOK_DRIVER_TWO)
    }

    @Synchronized
    override fun onUpgrade(sqLiteDatabase: SQLiteDatabase, i: Int, i1: Int) {
        LogUtils.d(TAG, "onUpgrade: ")
        rebuildAll(sqLiteDatabase)
    }

    @Synchronized
    override fun onDowngrade(sqLiteDatabase: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        LogUtils.d(TAG, "onDowngrade: ")
        rebuildAll(sqLiteDatabase)
    }

    private fun rebuildAll(sqLiteDatabase: SQLiteDatabase) {
        dropAllTable(sqLiteDatabase)
        sqLiteDatabase.execSQL(CREATE_FIRST_BOOK_DEFAULT)
        sqLiteDatabase.execSQL(CREATE_FIRST_BOOK_DRIVER_ONE)
        sqLiteDatabase.execSQL(CREATE_FIRST_BOOK_DRIVER_TWO)
        sqLiteDatabase.execSQL(CREATE_SECOND_BOOK_DEFAULT)
        sqLiteDatabase.execSQL(CREATE_SECOND_BOOK_DRIVER_ONE)
        sqLiteDatabase.execSQL(CREATE_SECOND_BOOK_DRIVER_TWO)
        sqLiteDatabase.execSQL(CREATE_THIEF_BOOK_DEFAULT)
        sqLiteDatabase.execSQL(CREATE_THIEF_BOOK_DRIVER_ONE)
        sqLiteDatabase.execSQL(CREATE_THIEF_BOOK_DRIVER_TWO)
        sharedHelper.clearSharedPreferences()
        EventBus.getDefault().post(HomeIconSelectedEvent(true, false, false))
    }

    @Synchronized
    fun insertData(db: SQLiteDatabase, TABLE_NAEM: String, list: List<IconBean>) {
        LogUtils.d(TAG, "insertData: $TABLE_NAEM")
        val size = queryListSize(db, TABLE_NAEM)
        if (size == 0) {
            for (iconBean in list) {
                val values = ContentValues()
                values.put(ITEM_PACKAGE, iconBean.packageName)
                db.insert(TABLE_NAEM, null, values)
            }
        } else {
            LogUtils.e(TAG, "insertDate Exception!!!!!!!!$size")
        }
    }

    // 注：jadx 反编译在此处产生 "throw th" 残段（重复 catch 被错误展开），实际语义仅为条件更新，已按逻辑还原
    @Synchronized
    fun updataItem(db: SQLiteDatabase, TABLE_NAEM: String, list: List<IconBean>, iPos: Int) {
        if (iPos < 0) {
            LogUtils.e(TAG, "updataItem(...) ->List does not contain position: ($iPos)!")
        } else if (iPos < list.size) {
            val values = ContentValues()
            values.put(ITEM_PACKAGE, list[iPos].packageName)
            val iRet = db.update(TABLE_NAEM, values, "_id=?", arrayOf((iPos + 1).toString() + ""))
            LogUtils.d(
                TAG,
                "updataItem(...) -> Position ($iPos,packageName:" + list[iPos].packageName + ") from list finished! Result:$iRet"
            )
        } else {
            LogUtils.e(TAG, "updataItem(...) ->List does not contain position: ($iPos)!")
        }
    }

    @Synchronized
    fun updataData(db: SQLiteDatabase, TABLE_NAEM: String, list: List<IconBean?>) {
        LogUtils.d(TAG, "updataData -> TABLE_NAEM:$TABLE_NAEM")
        var index = 1
        var cursor: Cursor? = db.rawQuery("select * from $TABLE_NAEM;", null)
        if (cursor != null && cursor.count > 0 && cursor.moveToNext()) {
            index = cursor.getInt(0)
            LogUtils.i(TAG, "updataData -> First key_id:$index")
        }
        cursor?.close()
        for (iconBean in list) {
            val values = ContentValues()
            if (iconBean != null) {
                values.put(ITEM_PACKAGE, iconBean.packageName)
                val iRet = db.update(TABLE_NAEM, values, "_id=?", arrayOf(index.toString() + ""))
                if (iRet <= 0) {
                    LogUtils.w(TAG, "updataData(...) -> update($index) failed! return:$iRet")
                }
                index++
            } else {
                LogUtils.w(TAG, "updataData(...) -> iconBean == null!")
            }
        }
    }

    @Synchronized
    fun queryList(
        db: SQLiteDatabase, TABLE_NAEM: String, dbMap: Map<String, IconBean>, list: MutableList<IconBean>
    ): MutableList<IconBean> {
        var isFindSvm = false
        list.clear()
        val cursor = db.rawQuery("select * from $TABLE_NAEM;", null)
        if (cursor != null && cursor.count > 0) {
            while (cursor.moveToNext()) {
                val packageName = cursor.getString(1)
                LogUtils.d(TAG, "queryList(...) -> packageName == $packageName")
                val ctx = mContext
                if (ctx != null && ctx.resources.getString(R.string.svm_package_name) == packageName) {
                    if (AppState.mCameraType != 2) {
                        LogUtils.w(TAG, "queryList(...) -> Does not support SVM!")
                    } else {
                        isFindSvm = true
                        val iconBean = dbMap[packageName]
                        if (iconBean != null) {
                            list.add(iconBean)
                        } else {
                            LogUtils.w(TAG, "queryList() -> Does not contain $packageName")
                        }
                    }
                } else if (ctx != null && ctx.resources.getString(R.string.air_seat_control_package_name) == packageName) {
                    val bSeatSupport = AppState.app.getAirSeatState() != -1
                    if (!bSeatSupport) {
                        LogUtils.w(TAG, "queryList(...) -> Does not support Seat control!")
                    } else {
                        val iconBean = dbMap[packageName]
                        if (iconBean != null) {
                            list.add(iconBean)
                        } else {
                            LogUtils.w(TAG, "queryList() -> Does not contain $packageName")
                        }
                    }
                } else if (ctx != null && ctx.resources.getString(R.string.ble_package_name) == packageName &&
                    !LauncherUtils.isBLEEnabled()
                ) {
                    LogUtils.w(TAG, "queryList(...) -> Does not support BLE!")
                } else {
                    val iconBean = dbMap[packageName]
                    if (iconBean != null) {
                        list.add(iconBean)
                    } else {
                        LogUtils.w(TAG, "queryList() -> Does not contain $packageName")
                    }
                }
            }
        }
        cursor.close()
        if (TABLE_NAEM.contains("item_position") && AppState.mCameraType == 2 &&
            LauncherUtils.isHighConfigurationCar() && !isFindSvm
        ) {
            val iconBean2 = IconBean()
            val ctx = mContext
            if (ctx != null) {
                iconBean2.name = ctx.getString(R.string.su2_Svm)
                iconBean2.packageName = ctx.getString(R.string.svm_package_name)
                iconBean2.className = ctx.getString(R.string.svm_class_name)
            }
            iconBean2.resource = R.drawable.su2_svm_icon_1
            iconBean2.resource1 = R.drawable.su2_svm_icon_2_nor
            iconBean2.resource2 = R.drawable.su2_svm_icon_3
            list.add(iconBean2)
            insetSingleData(db, TABLE_NAEM, iconBean2)
        }
        val rebootPackage = mContext?.getString(R.string.reboot_package_name)
        if (TABLE_NAEM.startsWith(LauncherUtils.ALL_MENU_TABLE_NAEM) && rebootPackage != null &&
            dbMap.containsKey(rebootPackage) && !list.any { it.packageName == rebootPackage }
        ) {
            dbMap[rebootPackage]?.let { list.add(it) }
        }
        return list
    }

    @Synchronized
    fun queryListSize(db: SQLiteDatabase, TABLE_NAEM: String): Int {
        val cursor = db.rawQuery("select * from $TABLE_NAEM;", null)
        val iReturn = cursor.count
        cursor.close()
        return iReturn
    }

    @Synchronized
    fun delectData(db: SQLiteDatabase, TABLE_NAEM: String) {
        db.delete(TABLE_NAEM, null, null)
    }

    @Synchronized
    fun clearTable(database: SQLiteDatabase, TABLE_NAEM: String) {
        database.execSQL("delete from $TABLE_NAEM")
    }

    @Synchronized
    fun insetSingleData(db: SQLiteDatabase, TABLE_NAEM: String, iconBean: IconBean) {
        val values = ContentValues()
        values.put(ITEM_PACKAGE, iconBean.packageName)
        LogUtils.d(TAG, "iconBean.packageName == " + iconBean.packageName)
        db.insert(TABLE_NAEM, null, values)
    }

    @Synchronized
    fun insetRadioSingleData(db: SQLiteDatabase, TABLE_NAEM: String, iconBean: IconBean) {
        LogUtils.d(TAG, "insetRadioSingleData()")
        val values = ContentValues()
        values.put(ITEM_TITLE, iconBean.name)
        values.put(ITEM_RADIO_INDEX, iconBean.packageName)
        db.insert(TABLE_NAEM, null, values)
    }

    @Synchronized
    fun delectSingleData(db: SQLiteDatabase, TABLE_NAEM: String, iconBean: IconBean) {
        LogUtils.d(TAG, "delectSingleData packageName == " + iconBean.packageName)
        db.delete(TABLE_NAEM, "item_package = ?", arrayOf(iconBean.packageName))
    }

    @Synchronized
    fun dropAllTable(db: SQLiteDatabase) {
        LogUtils.d(TAG, "dropAllTable()")
        val cursor = db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type ='table' AND name != 'sqlite_sequence'", null
        )
        if (cursor != null) {
            while (cursor.moveToNext()) {
                db.execSQL("DROP TABLE " + cursor.getString(0))
                LogUtils.d(TAG, "删除表 = " + cursor.getString(0))
            }
        }
        cursor?.close()
    }

    @Synchronized
    fun delectRadioSingleData(db: SQLiteDatabase, TABLE_NAEM: String, iconBean: IconBean) {
        LogUtils.d(TAG, "delectRadioSingleData itemtitle == " + iconBean.name)
        db.delete(TABLE_NAEM, "item_title = ?", arrayOf(iconBean.name))
    }

    @Synchronized
    fun deleteTableAllData(db: SQLiteDatabase, TABLE_NAEM: String) {
        db.delete(TABLE_NAEM, null, null)
    }

    @Synchronized
    fun queryRadioList(db: SQLiteDatabase, TABLE_NAEM: String, list: MutableList<IconBean>): MutableList<IconBean> {
        list.clear()
        val cursor = db.rawQuery("select * from $TABLE_NAEM;", null)
        if (cursor != null && cursor.count > 0) {
            while (cursor.moveToNext()) {
                val iconBean = IconBean()
                val title = cursor.getString(1)
                LogUtils.d(TAG, "queryList: packageName == $title")
                iconBean.name = title
                iconBean.packageName = cursor.getString(2)
                iconBean.resource = R.drawable.su2_radio_icon_1
                iconBean.resource1 = R.drawable.su2_radio_icon_2
                iconBean.resource2 = R.drawable.su2_radio_icon_3
                list.add(iconBean)
            }
        }
        cursor.close()
        return list
    }

    fun onDestroy() {
        myOpenHelper = null
        if (readDatabase != null && readDatabase!!.isOpen) {
            readDatabase!!.close()
        }
        readDatabase = null
    }

    companion object {
        const val ALL_MENU_TABLE_NAEM = "item_position"
        const val CREATE_FIRST_BOOK_DEFAULT =
            "create table item_position0 (_id integer primary key autoincrement, item_package text)"
        const val CREATE_FIRST_BOOK_DRIVER_ONE =
            "create table item_position1 (_id integer primary key autoincrement, item_package text)"
        const val CREATE_FIRST_BOOK_DRIVER_TWO =
            "create table item_position2 (_id integer primary key autoincrement, item_package text)"
        const val CREATE_SECOND_BOOK_DEFAULT =
            "create table my_menu_grid_list0 (_id integer primary key autoincrement, item_package text)"
        const val CREATE_SECOND_BOOK_DRIVER_ONE =
            "create table my_menu_grid_list1 (_id integer primary key autoincrement, item_package text)"
        const val CREATE_SECOND_BOOK_DRIVER_TWO =
            "create table my_menu_grid_list2 (_id integer primary key autoincrement, item_package text)"
        const val CREATE_THIEF_BOOK_DEFAULT =
            "create table my_menu_radio_grid_list0 (_id integer primary key autoincrement, item_title text, item_index text)"
        const val CREATE_THIEF_BOOK_DRIVER_ONE =
            "create table my_menu_radio_grid_list1 (_id integer primary key autoincrement, item_title text, item_index text)"
        const val CREATE_THIEF_BOOK_DRIVER_TWO =
            "create table my_menu_radio_grid_list2 (_id integer primary key autoincrement, item_title text, item_index text)"
        const val DELETE_SECOND_BOOK = "DELETE FROM sqlite_sequence"
        const val DROP_FIRST_BOOK = "drop table item_position"
        const val DROP_SECOND_BOOK = "drop table my_menu_grid_list"
        const val ITEM_PACKAGE = "item_package"
        const val ITEM_RADIO_INDEX = "item_index"
        const val ITEM_TITLE = "item_title"

        private const val TAG = "MyOpenHelper"
        private var myOpenHelper: MyOpenHelper? = null
        private var readDatabase: SQLiteDatabase? = null

        @JvmStatic
        fun getInstance(context: Context): MyOpenHelper {
            if (myOpenHelper == null) {
                synchronized(MyOpenHelper::class.java) {
                    if (myOpenHelper == null) {
                        myOpenHelper = MyOpenHelper(context, LauncherUtils.DB_NAME, null, 26)
                        if (!sqlTableIsExist(context, "my_menu_grid_list0")) {
                            LogUtils.d(TAG, "getInstance(...) -> It's not exit:my_menu_grid_list0")
                            getReadDatabase(context).execSQL(CREATE_SECOND_BOOK_DEFAULT)
                        }
                        if (!sqlTableIsExist(context, "my_menu_grid_list1")) {
                            LogUtils.d(TAG, "getInstance(...) -> It's not exit:my_menu_grid_list1")
                            getReadDatabase(context).execSQL(CREATE_SECOND_BOOK_DRIVER_ONE)
                        }
                        if (!sqlTableIsExist(context, "my_menu_grid_list2")) {
                            LogUtils.d(TAG, "getInstance(...) -> It's not exit:my_menu_grid_list2")
                            getReadDatabase(context).execSQL(CREATE_SECOND_BOOK_DRIVER_TWO)
                        }
                        if (!sqlTableIsExist(context, "my_menu_radio_grid_list0")) {
                            LogUtils.d(TAG, "getInstance(...) -> It's not exit:my_menu_radio_grid_list0")
                            getReadDatabase(context).execSQL(CREATE_THIEF_BOOK_DEFAULT)
                        }
                        if (!sqlTableIsExist(context, "my_menu_radio_grid_list1")) {
                            LogUtils.d(TAG, "getInstance(...) -> It's not exit:my_menu_radio_grid_list1")
                            getReadDatabase(context).execSQL(CREATE_THIEF_BOOK_DRIVER_ONE)
                        }
                        if (!sqlTableIsExist(context, "my_menu_radio_grid_list2")) {
                            LogUtils.d(TAG, "getInstance(...) -> It's not exit:my_menu_radio_grid_list2")
                            getReadDatabase(context).execSQL(CREATE_THIEF_BOOK_DRIVER_TWO)
                        }
                    }
                }
            }
            return myOpenHelper!!
        }

        @JvmStatic
        @Synchronized
        fun getReadDatabase(context: Context): SQLiteDatabase {
            if (readDatabase == null) {
                readDatabase = getInstance(context).readableDatabase
            }
            return readDatabase!!
        }

        @JvmStatic
        private fun sqlTableIsExist(context: Context, tableName: String?): Boolean {
            if (tableName == null) {
                return false
            }
            return try {
                val db = getInstance(context).readableDatabase
                val sql =
                    "select count(*) as c from Sqlite_master  where type ='table' and name ='" + tableName.trim() + "' "
                val cursor = db.rawQuery(sql, null)
                var result = false
                if (cursor.moveToNext()) {
                    val count = cursor.getInt(0)
                    if (count > 0) {
                        result = true
                    }
                }
                cursor.close()
                result
            } catch (e: Exception) {
                LogUtils.e(TAG, "sqlTableIsExist(...) -> Error!")
                false
            }
        }
    }
}
