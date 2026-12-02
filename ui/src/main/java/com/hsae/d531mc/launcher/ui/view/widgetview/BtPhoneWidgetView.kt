package com.hsae.d531mc.launcher.ui.view.widgetview
import com.hsae.d531mc.launcher.ui.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.ui.utils.LauncherUtils
import com.hsae.d531mc.launcher.core.bean.LauncherWidgetBtPhoneBean
import com.hsae.d531mc.launcher.core.utils.LogUtils
import com.hsae.d531mc.launcher.core.utils.PhoneBean
import com.hsae.d531mc.launcher.ui.adapter.PhoneWidgetListAdapter
import com.hsae.d531mc.launcher.ui.utils.StartActivityHelper
import com.hsae.d531mc.launcher.ui.slideing.WidgetSlidingChoose
import android.content.Context
import android.content.Intent
import android.text.TextUtils
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewStub
import android.widget.AdapterView
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListAdapter
import android.widget.ListView
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.autosdk.bt.phone.BtPhoneProxy
import com.hsae.autosdk.bt.phone.info.CallInfo
import com.hsae.autosdk.bt.phone.info.Contact
import com.hsae.autosdk.settings.AutoSettings
import com.hsae.d531mc.launcher.ui.R
class BtPhoneWidgetView : MyBaseWidgetView, LauncherPresenter.BtPhoneLisenter {
    val BTPOWER_STATUS_ON = 1
    private val CALLSTATUS_HELDSTATUSCHANGE = 9
    private val CALLSTATUS_HUNGUPCALL = 0
    private val CALLSTATUS_INCALL = 2
    private val CALLSTATUS_INCOMINGCALL = 1
    private val CALLSTATUS_OUTGOINGCALL = 3
    private val CALLSTATUS_THREEWAYCALL = 4
    private val START_TYPE = "START_TYPE"

    private var adapter: PhoneWidgetListAdapter? = null
    private var btCallingAccept: Button? = null
    private var btCallingHungup: Button? = null
    private var btConnectStatus: Int = 0
    private var btPhoneProxy: BtPhoneProxy? = null
    private var btThreeHangUp: Button? = null
    private var bthreeway: Boolean = false
    private var callInfo: CallInfo? = null
    private var currentCallStatus: Int = 0
    private var currentCallTime: String? = null
    private var currentNumber: String? = null
    private var imCallGoingHungup: Button? = null
    private var imCallingTitle: ImageView? = null
    private var isCalling: Boolean = false
    private var isPrivacy: Boolean = false
    private var list: MutableList<PhoneBean>? = null
    private var llCallBt: LinearLayout? = null
    private var llThreeBg: LinearLayout? = null
    private var llThreeWayCall: LinearLayout? = null
    private var lvPhoneList: ListView? = null
    private lateinit var mContext: Context
    private var mViewBtList: View? = null
    private var myOnclickLisenter: View.OnClickListener
    private var phoneList: List<Contact>? = null
    private var phoneRecordDownloadStatus: Int = 0
    private var rehonestopsecond: RelativeLayout? = null
    private var rephonestopfirst: RelativeLayout? = null
    private var rlBlPhone: RelativeLayout? = null
    private var rlCallingBg: RelativeLayout? = null
    private var rlFirstBg: RelativeLayout? = null
    private var rlSecondBg: RelativeLayout? = null
    private var rootView: View? = null
    private var tvBlphoneFirstName: TextView? = null
    private var tvBlphoneFirstNumber: TextView? = null
    private var tvBlphoneFirstTime: TextView? = null
    private var tvBlphoneSecondName: TextView? = null
    private var tvBlphoneSecondNumber: TextView? = null
    private var tvBlphoneSecondTime: TextView? = null
    private var tvCallGoingTitle: TextView? = null
    private var tvCallingName: TextView? = null
    private var tvCallingNumber: TextView? = null
    private var tvCallingTiTle: TextView? = null
    private var tvDefaultFirst: TextView? = null
    private var tvDefaultTitle: TextView? = null
    private var tvDownloading: TextView? = null
    private var tvFiestName: TextView? = null
    private var tvFiestTitle: TextView? = null
    private var tvFirstBumber: TextView? = null
    private var tvSecondBumber: TextView? = null
    private var tvSecondName: TextView? = null
    private var tvSecondTitle: TextView? = null
    private var updateing: Boolean = false

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        phoneRecordDownloadStatus = -1
        isCalling = false
        isPrivacy = false
        bthreeway = false
        updateing = false
        myOnclickLisenter = View.OnClickListener { view ->
            when (view.id) {
                R.id.bt_hang_up, R.id.bt_calling_hangup -> {
                    val callInfo = BtPhoneProxy.getInstance().getCallInfo()
                    if (callInfo != null) {
                        currentNumber = callInfo.getNumber()
                    }
                    val hangeUpResult = btPhoneProxy!!.hangupCall(currentNumber)
                    LogUtils.i(TAG, "hangupCall() hangeUpResult == $hangeUpResult")
                }
                R.id.bt_calling_accept -> BtPhoneProxy.getInstance().onTelOn()
                R.id.rl_phone_stop_first -> {
                    LogUtils.i(TAG, "switchCall_1")
                    BtPhoneProxy.getInstance().switchCall(2)
                    showThreeWayCall()
                }
                R.id.rl_phone_stop_second -> {
                    LogUtils.i(TAG, "switchCall_2")
                    BtPhoneProxy.getInstance().switchCall(2)
                    showThreeWayCall()
                }
                R.id.bt_three_hang_up -> {
                    bthreeway = true
                    BtPhoneProxy.getInstance().switchCall(1)
                    llThreeWayCall!!.visibility = View.GONE
                    showCallingView(1)
                    llCallBt!!.visibility = View.GONE
                    imCallGoingHungup!!.visibility = View.VISIBLE
                }
                R.id.rl_blphone -> {
                    LogUtils.i(TAG, "start bl phone activity")
                    val intent = Intent()
                    intent.flags = 270532608
                    if (!isCalling) {
                        if ((phoneList == null || phoneList!!.size <= 0) && tvDownloading!!.visibility != View.VISIBLE) {
                            startBtSetting()
                        } else {
                            LogUtils.d(TAG, "START_TYPE == 1")
                            intent.putExtra("START_TYPE", 1)
                            intent.setClassName(mContext!!.getString(R.string.btphone_package_name), mContext!!.getString(R.string.btphone_class_name))
                            mContext.startActivity(intent)
                        }
                    } else {
                        LogUtils.d(TAG, "START_TYPE == 0")
                        intent.putExtra("START_TYPE", 0)
                        intent.setClassName(mContext!!.getString(R.string.btphone_package_name), mContext!!.getString(R.string.btphone_calling_class_name))
                        mContext.startActivity(intent)
                    }
                }
            }
        }
        LogUtils.d(TAG, "BtPhoneWidgetView()")
        mContext = context
        list = ArrayList()
        btPhoneProxy = BtPhoneProxy.getInstance()
        PhoneBean()
        adapter = PhoneWidgetListAdapter(context, list!!)
        initView(context)
    }

    override fun onWidgetLanguageChanged() {
        LogUtils.d(TAG, "onBtPhoneLanguageChanged() ")
        tvDefaultTitle!!.text = mContext.resources.getString(R.string.widget_blphone_title)
        tvDefaultFirst!!.text = mContext.resources.getString(R.string.widget_blphone_default_first)
    }

    override fun onCreate() {
        LogUtils.i(TAG, " onCreate() ")
    }

    override fun onStart() {
        LogUtils.d(TAG, " onStart() ")
    }

    override fun onResume() {
        if (btConnectStatus == 2) {
            isPrivacy = BtPhoneProxy.getInstance().getPrivacy(null)
        }
        if (btConnectStatus == 2 && phoneList != null && phoneList!!.size != 0 && phoneRecordDownloadStatus == 2 && !isCalling) {
            showCallList()
        }
    }

    override fun onStop() {
        LogUtils.i(TAG, " onStop() ")
    }

    override fun onDestroy() {}

    override fun isCreated(): Boolean = false

    override fun registLisenter(presenter: LauncherPresenter) {
        LogUtils.d(TAG, "registBtPhoneLisenter()")
        presenter.registBtPhoneLisenter(this)
        LauncherPresenter.getInstance(mContext)!!.setCallStatus(-1)
        LauncherPresenter.getInstance(mContext)!!.setConnectStatus(-1)
        LauncherPresenter.getInstance(mContext)!!.setDownloadStatus(-1)
    }

    override fun unRegistLisenter(presenter: LauncherPresenter) {
        LogUtils.d(TAG, "unBtPhoneLisenter()")
        presenter.unBtPhoneLisenter()
    }

    private fun initView(context: Context) {
        LogUtils.d(TAG, "initView()")
        removeAllViews()
        rootView = LayoutInflater.from(context).inflate(R.layout.widget_blphone_layout, this as ViewGroup, false)
        rlBlPhone = rootView!!.findViewById(R.id.rl_blphone)
        tvDefaultTitle = rootView!!.findViewById(R.id.widget_blphone_title)
        tvDefaultFirst = rootView!!.findViewById(R.id.tv_default_first)
        tvDownloading = rootView!!.findViewById(R.id.tv_dowlonding)
        rlCallingBg = rootView!!.findViewById(R.id.rl_phone_calling_bg)
        imCallingTitle = rootView!!.findViewById(R.id.im_blphone_calling)
        tvCallingTiTle = rootView!!.findViewById(R.id.iv_blphone_calling)
        tvCallGoingTitle = rootView!!.findViewById(R.id.iv_blphone_calling_going)
        tvCallingName = rootView!!.findViewById(R.id.tv_calling_name)
        tvCallingNumber = rootView!!.findViewById(R.id.tv_calling_number)
        imCallGoingHungup = rootView!!.findViewById(R.id.bt_hang_up)
        llCallBt = rootView!!.findViewById(R.id.ll_calling_bt)
        btCallingAccept = rootView!!.findViewById(R.id.bt_calling_accept)
        btCallingHungup = rootView!!.findViewById(R.id.bt_calling_hangup)
        llThreeBg = rootView!!.findViewById(R.id.ll_phone_three)
        rlFirstBg = rootView!!.findViewById(R.id.rl_phone_stop_first)
        tvFiestTitle = rootView!!.findViewById(R.id.widget_blphone_stop_title_first)
        tvFiestName = rootView!!.findViewById(R.id.tv_stop_calling_name_first)
        tvFirstBumber = rootView!!.findViewById(R.id.tv_stop_calling_number_first)
        rlSecondBg = rootView!!.findViewById(R.id.rl_phone_stop_second)
        tvSecondTitle = rootView!!.findViewById(R.id.widget_blphone_stop_title_second)
        tvSecondName = rootView!!.findViewById(R.id.tv_stop_calling_name_first_second)
        tvSecondBumber = rootView!!.findViewById(R.id.tv_stop_calling_number_first)
        llThreeWayCall = rootView!!.findViewById(R.id.ll_phone_three)
        rephonestopfirst = rootView!!.findViewById(R.id.rl_phone_stop_first)
        rehonestopsecond = rootView!!.findViewById(R.id.rl_phone_stop_second)
        tvBlphoneFirstTime = rootView!!.findViewById(R.id.widget_blphone_stop_title_first)
        tvBlphoneFirstNumber = rootView!!.findViewById(R.id.tv_stop_calling_number_first)
        tvBlphoneFirstName = rootView!!.findViewById(R.id.tv_stop_calling_name_first)
        tvBlphoneSecondNumber = rootView!!.findViewById(R.id.tv_stop_calling_number_first_second)
        tvBlphoneSecondName = rootView!!.findViewById(R.id.tv_stop_calling_name_first_second)
        tvBlphoneSecondTime = rootView!!.findViewById(R.id.widget_blphone_stop_title_second)
        btThreeHangUp = rootView!!.findViewById(R.id.bt_three_hang_up)
        imCallGoingHungup!!.setOnClickListener(myOnclickLisenter)
        btCallingAccept!!.setOnClickListener(myOnclickLisenter)
        btCallingHungup!!.setOnClickListener(myOnclickLisenter)
        btThreeHangUp!!.setOnClickListener(myOnclickLisenter)
        rephonestopfirst!!.setOnClickListener(myOnclickLisenter)
        rehonestopsecond!!.setOnClickListener(myOnclickLisenter)
        rlBlPhone!!.setOnClickListener(myOnclickLisenter)
        rlBlPhone!!.setOnLongClickListener { view ->
            val intent = Intent(mContext, WidgetSlidingChoose::class.java)
            LauncherUtils.startActivityAsCurrentUser(mContext, intent, true)
            true
        }
    }

    override fun getView(): View? = rootView

    override fun onUpBtPhoneView(btPhoneBean: LauncherWidgetBtPhoneBean) {}

    override fun onUpdateBtConnectStatus(btConnectionStatus: Int) {
        LogUtils.d(TAG, "onUpdateBtConnectStatus() btConnectionStatus == $btConnectionStatus")
        btConnectStatus = btConnectionStatus
        updateBtStatus(btConnectionStatus)
    }

    override fun onUpdateCallInfo(bluetoothPhoneBean: LauncherWidgetBtPhoneBean) {
        LogUtils.d(TAG, "onUpdateCallInfo() ")
        val info = bluetoothPhoneBean!!.callInfo
        if (info != null) {
            currentNumber = bluetoothPhoneBean!!.callInfo!!.getNumber()
        }
        LogUtils.i(TAG, "onUpdateCallInfo -> CALL_INFO_TYPE currentNumber:$currentNumber")
    }

    override fun onUpdateCallTime(number: String?, time: String?) {
        LogUtils.i(TAG, "onUpdateCallTime() number:$number,time:$time")
        updateCallTime(time!!)
    }

    override fun onUpdatePhoneRecordDownloadStatus(downloadStatus: Int) {
        phoneRecordDownloadStatus = downloadStatus
        LogUtils.i(TAG, "onUpdatePhoneRecordDownloadStatus() downloadStatus == $downloadStatus")
        if (!isCalling) {
            updateRecordStatus(downloadStatus)
        }
    }

    override fun onPhoneRecordUpdated() {
        LogUtils.d(TAG, "onPhoneRecordUpdated() ")
        phoneList = btPhoneProxy!!.getPhoneRecord(-1, -1)
        if (phoneList == null || phoneList!!.size == 0) {
            LogUtils.i(TAG, "updateRecordStatus -> 无可用通话记录")
            tvDefaultTitle!!.visibility = View.GONE
            tvDefaultFirst!!.visibility = View.GONE
            tvDownloading!!.setText(R.string.widget_blphone_no_record)
            tvDownloading!!.visibility = View.VISIBLE
            if (lvPhoneList != null) {
                lvPhoneList!!.visibility = View.GONE
            }
            return
        }
        list!!.clear()
        for (contact in phoneList!!) {
            val phoneBean = PhoneBean()
            contact.getName()
            val phoneType = contact.getType()
            phoneBean.name = contact.getName()
            phoneBean.number = contact.getNumbers()[0]
            phoneBean.phoneType = phoneType
            list!!.add(phoneBean)
        }
        LogUtils.i(TAG, "updateRecordStatus -> 更新通话记录")
        adapter!!.notifyDataSetChanged()
    }

    override fun onUpdateCallStatus(status: Int) {
        LogUtils.i(TAG, "onUpdateCallStatus() status == $status")
        updateCallStatus(status)
    }

    private fun updateCallStatus(callStatus: Int) {
        LogUtils.i(TAG, "updateCallStatus -> callStatus:$callStatus,btConnectStatus:$btConnectStatus")
        if (callStatus != 0) {
            isCalling = true
            LogUtils.d(TAG, "updateCallStatus -> On-call state!")
        } else {
            isCalling = false
            LogUtils.d(TAG, "updateCallStatus -> Hung up state!")
        }
        when (callStatus) {
            0 -> {
                LogUtils.i(TAG, "CALLSTATUS_HUNGUPCALL")
                rlCallingBg!!.visibility = View.GONE
                if (phoneRecordDownloadStatus != 2 && updateing) {
                    LogUtils.i(TAG, "updateCallStatus -> CALLSTATUS_HUNGUPCALL -> Downloading")
                    if (llThreeBg!!.visibility == View.VISIBLE) {
                        llThreeBg!!.visibility = View.GONE
                    }
                    tvDownloading!!.setText(R.string.widget_blphone_dowloading)
                    tvDownloading!!.visibility = View.VISIBLE
                } else if (btConnectStatus == 2) {
                    if (phoneList == null || phoneList!!.size == 0) {
                        if (phoneRecordDownloadStatus == 2 && updateing) {
                            updateRecordStatus(2)
                        } else if (phoneRecordDownloadStatus == 2 && !updateing) {
                            updateRecordStatus(2)
                        }
                    } else {
                        showCallList()
                    }
                }
            }
            1 -> {
                LogUtils.i(TAG, "CALLSTATUS_INCOMINGCALL")
                showCallingView(1)
            }
            2 -> {
                LogUtils.i(TAG, "CALLSTATUS_INCALL")
                val callInfo1 = BtPhoneProxy.getInstance().getCallInfo()
                if (callInfo1 != null) {
                    val statuscount = callInfo1.getCallCount()
                    if (statuscount >= 2) {
                        showThreeWayCall()
                    } else {
                        showCallingView(2)
                    }
                }
                llCallBt!!.visibility = View.GONE
                imCallGoingHungup!!.visibility = View.VISIBLE
            }
            3 -> {
                LogUtils.i(TAG, "CALLSTATUS_OUTGOINGCALL")
                val callInfo2 = BtPhoneProxy.getInstance().getCallInfo()
                if (callInfo2 != null) {
                    val statuscount2 = callInfo2.getCallCount()
                    if (statuscount2 >= 2) {
                        showThreeWayCall()
                    } else {
                        showCallingView(3)
                    }
                }
            }
            4 -> LogUtils.i(TAG, "CALLSTATUS_THREEWAYCALL")
            9 -> {
                LogUtils.i(TAG, "CALLSTATUS_HELDSTATUSCHANGE")
                showThreeWayCall()
                val callInfo = BtPhoneProxy.getInstance().getCallInfo()
                if (callInfo != null) {
                    val statuscount3 = callInfo.getCallCount()
                    if (statuscount3 == 1) {
                        llThreeWayCall!!.visibility = View.GONE
                        showCallingView(1)
                        llCallBt!!.visibility = View.GONE
                        imCallGoingHungup!!.visibility = View.VISIBLE
                    }
                }
            }
        }
    }

    private fun updateRecordStatus(phoneRecordDownloadStatus: Int) {
        LogUtils.i(TAG, "updateRecordStatus() phoneRecordDownloadStatus == $phoneRecordDownloadStatus")
        if (btConnectStatus != 2) {
            updateing = false
            tvDownloading!!.visibility = View.GONE
            LogUtils.w(TAG, "updateRecordStatus -> 蓝牙状态不可用,不做页面更新")
            return
        }
        if (phoneRecordDownloadStatus == 1) {
            tvDefaultTitle!!.visibility = View.GONE
            tvDefaultFirst!!.visibility = View.GONE
            if (lvPhoneList != null) {
                lvPhoneList!!.visibility = View.GONE
            }
            LogUtils.i(TAG, "updateCallStatus -> CALLSTATUS_HUNGUPCALL -> Downloading")
            if (llThreeBg!!.visibility == View.VISIBLE) {
                llThreeBg!!.visibility = View.GONE
            }
            tvDownloading!!.visibility = View.VISIBLE
            tvDownloading!!.setText(R.string.widget_blphone_dowloading)
            updateing = true
            return
        }
        updateing = false
        phoneList = btPhoneProxy!!.getPhoneRecord(-1, -1)
        if (phoneList == null || phoneList!!.size == 0) {
            LogUtils.d(TAG, "updateRecordStatus() 无可用通话记录")
            tvDefaultTitle!!.visibility = View.GONE
            tvDefaultFirst!!.visibility = View.GONE
            LogUtils.d(TAG, "下载完成")
            if (lvPhoneList != null) {
                lvPhoneList!!.visibility = View.GONE
            }
            tvDownloading!!.setText(R.string.widget_blphone_no_record)
            tvDownloading!!.visibility = View.VISIBLE
            return
        }
        LogUtils.d(TAG, "updateRecordStatus() -> Update call lists!")
        list!!.clear()
        for (contact in phoneList!!) {
            val phoneBean = PhoneBean()
            contact.getName()
            val phoneType = contact.getType()
            phoneBean.name = contact.getName()
            phoneBean.number = contact.getNumbers()[0]
            phoneBean.phoneType = phoneType
            list!!.add(phoneBean)
        }
        showCallList()
        adapter!!.notifyDataSetChanged()
    }

    private fun updateCallTime(currentTime: String) {
        LogUtils.i(TAG, "updateCallTime() currentTime == $currentTime")
        tvCallingTiTle!!.text = currentTime
        val callInfo = BtPhoneProxy.getInstance().getCallInfo()
        if (callInfo != null && !TextUtils.isEmpty(callInfo.getName()) && !isPrivacy) {
            LogUtils.d(TAG, "updateCallTime phone name = " + callInfo.getName())
            tvCallingName!!.text = callInfo.getName()
        } else if (isPrivacy || (callInfo != null && TextUtils.isEmpty(callInfo.getName()))) {
            tvCallingName!!.text = mContext.getString(R.string.unkown)
        }
        if (callInfo != null && callInfo.getNumber() != null) {
            LogUtils.d(TAG, "updateCallTime phone number = " + callInfo.getNumber())
            tvCallingNumber!!.text = callInfo.getNumber()
        }
        if (callInfo != null) {
            val statuscount = callInfo.getCallCount()
            if (statuscount >= 2) {
                showThreeWayCall()
            } else {
                showCallingView(2)
            }
        }
        if (callInfo != null) {
            if (callInfo.getIndex() == 1) {
                LogUtils.d(TAG, "updateCallTime -> 1")
                if (callInfo.getCallTime() != null) {
                    tvBlphoneFirstTime!!.text = currentTime
                    tvBlphoneFirstTime!!.setTextColor(mContext.resources.getColor(R.color.blue))
                    tvBlphoneSecondTime!!.text = mContext.getString(R.string.wait_for)
                    tvBlphoneSecondTime!!.setTextColor(mContext.resources.getColor(R.color.red))
                }
            } else if (callInfo.getIndex() == 2) {
                LogUtils.d(TAG, "updateCallTime -> 2")
                tvBlphoneFirstTime!!.text = mContext.getString(R.string.wait_for)
                tvBlphoneFirstTime!!.setTextColor(mContext.resources.getColor(R.color.red))
                tvBlphoneSecondTime!!.text = currentTime
                tvBlphoneSecondTime!!.setTextColor(mContext.resources.getColor(R.color.blue))
            }
        }
    }

    private fun updateBtStatus(btConnectionStatus: Int) {
        LogUtils.i(TAG, "updateBtStatus -> btConnectionStatus == $btConnectionStatus")
        if (btConnectionStatus != 2) {
            LogUtils.d(TAG, "updateBtStatus -> Bluetooth is not available!")
            if (lvPhoneList != null) {
                lvPhoneList!!.visibility = View.GONE
                rlBlPhone!!.removeView(mViewBtList)
            }
            updateing = false
            phoneRecordDownloadStatus = -1
            rlCallingBg!!.visibility = View.GONE
            llThreeBg!!.visibility = View.GONE
            tvDownloading!!.visibility = View.GONE
            tvDefaultTitle!!.visibility = View.VISIBLE
            tvDefaultFirst!!.visibility = View.VISIBLE
            if (phoneList != null) {
                (phoneList as? MutableList<Contact>)?.clear()
            }
            isCalling = false
        } else {
            LogUtils.d(TAG, "updateBtStatus -> Bluetooth is available!")
            if (tvDefaultTitle!!.visibility == View.VISIBLE) {
                tvDefaultTitle!!.visibility = View.GONE
                tvDefaultFirst!!.visibility = View.GONE
                tvDownloading!!.setText(R.string.widget_blphone_no_record)
                tvDownloading!!.visibility = View.VISIBLE
                if (lvPhoneList != null) {
                    lvPhoneList!!.visibility = View.GONE
                }
            }
        }
    }

    private fun showCallingView(type: Int) {
        LogUtils.i(TAG, "showCallingView -> type:$type")
        tvDownloading!!.visibility = View.GONE
        llThreeBg!!.visibility = View.GONE
        tvDefaultTitle!!.visibility = View.GONE
        tvDefaultFirst!!.visibility = View.GONE
        if (lvPhoneList != null) {
            lvPhoneList!!.visibility = View.GONE
        }
        val callInfo = BtPhoneProxy.getInstance().getCallInfo()
        isPrivacy = BtPhoneProxy.getInstance().getPrivacy(null)
        if (callInfo != null && !TextUtils.isEmpty(callInfo.getName()) && !isPrivacy) {
            LogUtils.d(TAG, "showCallingView -> phone name = " + callInfo.getName())
            tvCallingName!!.text = callInfo.getName()
        } else {
            tvCallingName!!.text = mContext.getString(R.string.unkown)
        }
        if (callInfo != null && callInfo.getNumber() != null) {
            LogUtils.d(TAG, "showCallingView -> phone number = " + callInfo.getNumber())
            tvCallingNumber!!.text = callInfo.getNumber()
        }
        rlCallingBg!!.visibility = View.VISIBLE
        when (type) {
            1 -> {
                tvCallingTiTle!!.setText(R.string.widget_blphone_calling)
                imCallGoingHungup!!.visibility = View.GONE
                llCallBt!!.visibility = View.VISIBLE
                LogUtils.d(TAG, "showCallingView -> Show the answer/hang widget!")
            }
            3 -> {
                tvCallingTiTle!!.setText(R.string.widget_blphone_going)
                llCallBt!!.visibility = View.GONE
                imCallGoingHungup!!.visibility = View.VISIBLE
                LogUtils.d(TAG, "showCallingView -> Show the hang up widget!")
            }
        }
    }

    private fun showCallList() {
        isPrivacy = BtPhoneProxy.getInstance().getPrivacy(null)
        LogUtils.i(TAG, "showCallList -> isPrivacy:$isPrivacy")
        if (!isPrivacy) {
            LogUtils.d(TAG, "showCallList() -> Open mode!")
            tvDownloading!!.visibility = View.GONE
            rlCallingBg!!.visibility = View.GONE
            llThreeBg!!.visibility = View.GONE
            tvDefaultTitle!!.visibility = View.GONE
            tvDefaultFirst!!.visibility = View.GONE
            val viewStub = rootView!!.findViewById<ViewStub>(R.id.vs_btphone_list)
            if (viewStub != null) {
                mViewBtList = viewStub.inflate()
                lvPhoneList = rootView!!.findViewById(R.id.lv_phone_list)
                lvPhoneList!!.addFooterView(ViewStub(mContext))
                lvPhoneList!!.setAdapter(adapter as ListAdapter)
                lvPhoneList!!.setOnItemClickListener(AdapterView.OnItemClickListener { adapterView, view, i, l ->
                    var result = false
                    try {
                        result = btPhoneProxy!!.requestDialCall(list!![i].number)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    LogUtils.i(TAG, "requestDialCall result == $result")
                })
                lvPhoneList!!.setOnItemLongClickListener(AdapterView.OnItemLongClickListener { parent, view, position, id ->
                    LogUtils.d(TAG, "OnItemLongClickListener() -> startWidgetSlidingActivity()!")
                    StartActivityHelper.getInstance(mContext)!!.startWidgetSlidingActivity(true)
                    true
                })
            } else if (rlBlPhone!!.indexOfChild(mViewBtList) == -1) {
                rlBlPhone!!.addView(mViewBtList)
            }
            lvPhoneList!!.visibility = View.VISIBLE
        } else {
            LogUtils.d(TAG, "showCallList() -> Privacy mode!")
            tvDownloading!!.visibility = View.VISIBLE
            tvDownloading!!.setText(R.string.widget_blphone_privacy)
            rlCallingBg!!.visibility = View.GONE
            llThreeBg!!.visibility = View.GONE
            tvDefaultTitle!!.visibility = View.GONE
            tvDefaultFirst!!.visibility = View.GONE
            if (lvPhoneList != null) {
                lvPhoneList!!.visibility = View.GONE
            }
        }
    }

    private fun showThreeWayCall() {
        val callInfo = BtPhoneProxy.getInstance().getCallInfo()
        rlCallingBg!!.visibility = View.GONE
        tvDownloading!!.visibility = View.GONE
        tvDefaultTitle!!.visibility = View.GONE
        tvDefaultFirst!!.visibility = View.GONE
        if (lvPhoneList != null) {
            lvPhoneList!!.visibility = View.GONE
        }
        llThreeWayCall!!.visibility = View.VISIBLE
        isPrivacy = BtPhoneProxy.getInstance().getPrivacy(null)
        if (callInfo != null && callInfo.getIndex() == 1) {
            LogUtils.i(TAG, "showThreeWayCall -> 1 getThreeName:" + callInfo.getThreeName() + ",getName:" + callInfo.getName())
            rlFirstBg!!.isClickable = false
            rlSecondBg!!.isClickable = true
            if (callInfo.getName() != null && !isPrivacy) {
                tvBlphoneFirstName!!.text = callInfo.getName()
            } else {
                tvBlphoneFirstName!!.text = ""
            }
            if (callInfo.getCallTime() != null) {
                tvBlphoneFirstTime!!.text = callInfo.getCallTime()
                tvBlphoneFirstTime!!.setTextColor(mContext.resources.getColor(R.color.blue))
                tvBlphoneSecondTime!!.text = mContext.getString(R.string.wait_for)
                tvBlphoneSecondTime!!.setTextColor(mContext.resources.getColor(R.color.red))
            }
            if (callInfo.getNumber() != null) {
                tvBlphoneFirstNumber!!.text = callInfo.getNumber()
            }
            if (callInfo.getThreeName() != null && !isPrivacy) {
                tvBlphoneSecondName!!.text = callInfo.getThreeName()
            } else {
                tvBlphoneSecondName!!.text = ""
            }
            if (callInfo.getThreeNumber() != null) {
                tvBlphoneSecondNumber!!.text = callInfo.getThreeNumber()
            }
        } else if (callInfo != null) {
            if (callInfo.getIndex() == 2 || callInfo.getIndex() == 0) {
                LogUtils.i(TAG, "showThreeWayCall -> 2 getThreeName:" + callInfo.getThreeName() + ",getName:" + callInfo.getName())
                rlFirstBg!!.isClickable = true
                rlSecondBg!!.isClickable = false
                if (callInfo.getName() != null && !isPrivacy) {
                    tvBlphoneFirstName!!.text = callInfo.getName()
                } else {
                    tvBlphoneFirstName!!.text = ""
                }
                if (callInfo.getCallTime() != null) {
                    tvBlphoneFirstTime!!.text = mContext.getString(R.string.wait_for)
                    tvBlphoneFirstTime!!.setTextColor(mContext.resources.getColor(R.color.red))
                    if (callInfo.getIndex() == 0) {
                        tvBlphoneSecondTime!!.setText(R.string.widget_blphone_calling_going)
                    } else {
                        tvBlphoneSecondTime!!.text = callInfo.getCallTime()
                    }
                    tvBlphoneSecondTime!!.setTextColor(mContext.resources.getColor(R.color.blue))
                }
                if (callInfo.getNumber() != null) {
                    tvBlphoneFirstNumber!!.text = callInfo.getNumber()
                }
                if (callInfo.getThreeName() != null && !isPrivacy) {
                    tvBlphoneSecondName!!.text = callInfo.getThreeName()
                } else {
                    tvBlphoneSecondName!!.text = ""
                }
                if (callInfo.getThreeNumber() != null) {
                    tvBlphoneSecondNumber!!.text = callInfo.getThreeNumber()
                }
            }
        }
    }

    private fun startBtSetting() {
        LogUtils.i(TAG, "startBtSetting() ")
        var page = 0
        if (BtPhoneProxy.getInstance().getBTPowerStatus() == BTPOWER_STATUS_ON) {
            page = 8
        }
        AutoSettings.getInstance().startSettingForPage(mContext, page, null)
    }

    companion object {
        private const val CONNECTED_STATUS = "connected_status"
        private const val START_PAGE = "start_page"
        private const val TAG = "BtPhoneWidgetView"
    }
}
