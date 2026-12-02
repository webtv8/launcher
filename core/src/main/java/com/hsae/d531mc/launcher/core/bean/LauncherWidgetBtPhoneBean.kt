package com.hsae.d531mc.launcher.core.bean
import com.hsae.autosdk.bt.phone.info.CallInfo
import com.hsae.autosdk.bt.phone.info.Contact

class LauncherWidgetBtPhoneBean {
    var type: Int = 0
    var btConnectStatus: Int = 0
    var callInfo: CallInfo? = null
    var currentCallTime: String? = null
    var phoneRecordDownloadStatus: Int = 0
    var currentCallStatus: Int = 0
    var phoneList: List<Contact>? = null
}
