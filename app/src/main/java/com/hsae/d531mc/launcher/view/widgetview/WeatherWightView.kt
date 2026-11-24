package com.hsae.d531mc.launcher.view.widgetview

import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.NetworkInfo
import android.os.Bundle
import android.os.Handler
import android.os.RemoteException
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import com.hsae.autosdk.air.Air
import com.hsae.autosdk.autotest.AutomationTest
import com.hsae.autosdk.bt.phone.BtPhoneProxy
import com.hsae.d531mc.airconditioner.constant.Constant
import com.hsae.d531mc.launcher.LauncherApplication
import com.hsae.d531mc.launcher.R
import com.hsae.d531mc.launcher.adapter.MyGridViewAdapter
import com.hsae.d531mc.launcher.bean.LauncherWidgetWeatherBean
import com.hsae.d531mc.launcher.presenter.LauncherPresenter
import com.hsae.d531mc.launcher.slideing.WidgetSlidingChoose
import com.hsae.d531mc.launcher.utils.LauncherUtils
import com.hsae.d531mc.launcher.utils.LogUtils
import com.hsae.d531mc.launcher.utils.StartActivityHelper
import com.hsae.d531mc.launcher.utils.UserInfoCollection
import java.util.Calendar

class WeatherWightView : MyBaseWidgetView, LauncherPresenter.WeatherLisenter {
    private var day: Int = 0
    private var hour: Int = 0
    private var ivRefresh: ImageView? = null
    private var ivWeatherIcon: ImageView? = null
    private var llHttpNotConnect: LinearLayout? = null
    private lateinit var mContext: Context
    var mHandler: Handler? = null
    private val mLocationListener: LocationListener
    private var mLocationManager: LocationManager? = null
    private lateinit var mRunnableClickEvent: Runnable
    private lateinit var mRunnableGetWeatherInfo: Runnable
    private var mTemperature: Double = 0.toDouble()
    private var mbAlreadyUpdate: Boolean = false
    private var miReqCount: Int = 0
    private var minute: Int = 0
    private val mlClickLastTime: LongArray
    private var month: Int = 0
    private var newworkConnectStatus: Boolean = false
    private var rlConnectedBg: RelativeLayout? = null
    private var rlNotConnectBg: RelativeLayout? = null
    private var rlWeatherBg: RelativeLayout? = null
    private var rootView: View? = null
    private var strHour: String? = null
    private var strMinute: String? = null
    private var tvAirQuality: TextView? = null
    private var tvBlueLinkNotConnect: TextView? = null
    private var tvCityName: TextView? = null
    private var tvConditionString: TextView? = null
    private var tvConnectTitle: TextView? = null
    private var tvConnecting: TextView? = null
    private var tvCurrentTemperature: TextView? = null
    private var tvNoConnectText: TextView? = null
    private var tvNotConnectTitle: TextView? = null
    private var tvOutSideTemprature: TextView? = null
    private var tvOutSideText: TextView? = null
    private var tvRefresh: TextView? = null
    private var tvRefreshClock: TextView? = null
    private var tvRefreshData: TextView? = null
    private var tvTemperaturemin: TextView? = null
    private var weather_condition_string: String? = null
    private var year: Int = 0

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr) {
        newworkConnectStatus = false
        mTemperature = -273.15
        mHandler = Handler()
        weather_condition_string = ""
        mlClickLastTime = LongArray(1)
        mLocationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                LogUtils.i(TAG, "LocationListener() -> onLocationChanged() -> location:$location")
                startGetWeatherInfo()
            }

            override fun onProviderDisabled(provider: String) {
                LogUtils.i(TAG, "LocationListener() -> onProviderDisabled() -> Provider now is disabled..")
            }

            override fun onProviderEnabled(provider: String) {
                LogUtils.i(TAG, "LocationListener() -> onProviderEnabled() -> Provider now is enabled..")
            }

            override fun onStatusChanged(provider: String, status: Int, extras: Bundle) {
                LogUtils.i(TAG, "LocationListener() -> onStatusChanged() -> status:$status")
            }
        }
        mRunnableClickEvent = Runnable {
            if (!isShowDialog()) {
                if (mHandler == null) {
                    startGetWeatherInfo()
                    try {
                        LogUtils.i(TAG, "OnClickListener -> sendSvmToMap(6)!")
                        AutomationTest.getInstance().sendSvmToMap(6)
                        UserInfoCollection.getInstance(mContext).startWeatherPageCollection()
                        return@Runnable
                    } catch (e: Exception) {
                        e.printStackTrace()
                        return@Runnable
                    }
                }
                mHandler!!.postDelayed({
                    startGetWeatherInfo()
                    try {
                        LogUtils.d(TAG, "OnClickListener delay 50 -> sendSvmToMap(6)!")
                        AutomationTest.getInstance().sendSvmToMap(6)
                        UserInfoCollection.getInstance(mContext).startWeatherPageCollection()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }, 50L)
            }
        }
        mRunnableGetWeatherInfo = object : Runnable {
            override fun run() {
                if (!mbAlreadyUpdate) {
                    if (miReqCount >= 18) {
                        LogUtils.e(TAG, "mRunnableGetWeatherInfo -> miReqCount >= 18 Update failed!")
                        return
                    }
                    miReqCount++
                    sendWeatherBroad()
                    if (newworkConnectStatus) {
                        if (mHandler != null) {
                            mHandler!!.postDelayed(this, 10000L)
                            LogUtils.d(TAG, "mRunnableGetWeatherInfo -> postDelayed 10000 ! newworkConnectStatus:true，miReqCount:$miReqCount")
                        }
                        return
                    }
                    LogUtils.w(TAG, "mRunnableGetWeatherInfo -> newworkConnectStatus:false，miReqCount:$miReqCount,Update failed!")
                    return
                }
                LogUtils.i(TAG, "mRunnableGetWeatherInfo -> Update ok!")
                miReqCount = 0
            }
        }
        LogUtils.d(TAG, "WeatherWightView()")
        mContext = context
        initView(context)
    }

    override fun onWidgetLanguageChanged() {
        LogUtils.d(TAG, "onWeatherLanguageChanged")
        tvConnectTitle!!.text = mContext.resources.getString(R.string.widget_weather_title)
        tvNotConnectTitle!!.text = mContext.resources.getString(R.string.widget_weather_title)
        tvConnecting!!.text = mContext.resources.getString(R.string.widget_weather_connecting_text)
        tvOutSideText!!.text = mContext.resources.getString(R.string.widget_weather_not_http_connect_out_side_text)
        tvRefresh!!.text = mContext.resources.getString(R.string.widget_weather_temperature_time)
        updateWeatherContent(tvConditionString, weather_condition_string)
    }

    override fun onCreate() {
        LogUtils.d(TAG, "onCreate() ")
        mbAlreadyUpdate = false
        startGetWeatherInfo()
        if (mContext != null) {
            mLocationManager = mContext.getSystemService("location") as LocationManager
            mLocationManager!!.requestLocationUpdates("gps", 6000L, 10.0f, mLocationListener)
        }
    }

    override fun onStart() {
        LogUtils.i(TAG, "onStart()")
    }

    override fun onResume() {}

    override fun onStop() {
        LogUtils.i(TAG, "onStop()")
    }

    override fun onDestroy() {
        if (mLocationManager != null) {
            mLocationManager!!.removeUpdates(mLocationListener)
        }
    }

    override fun isCreated(): Boolean = false

    override fun registLisenter(presenter: LauncherPresenter) {
        LogUtils.d(TAG, "registLisenter")
        presenter.registWeatherLisenter(this)
    }

    override fun unRegistLisenter(presenter: LauncherPresenter) {
        LogUtils.d(TAG, "unRegistLisenter")
    }

    private fun initView(context: Context) {
        LogUtils.d(TAG, "initView()")
        removeAllViews()
        rootView = LayoutInflater.from(context).inflate(R.layout.widget_weather_layout, this as ViewGroup, false)
        rlWeatherBg = rootView!!.findViewById(R.id.rl_weather_bg)
        tvConnectTitle = rootView!!.findViewById(R.id.widget_weather_title)
        tvNotConnectTitle = rootView!!.findViewById(R.id.widget_not_connect_weather_title)
        rlConnectedBg = rootView!!.findViewById(R.id.rl_weather_connected_bg)
        tvCurrentTemperature = rootView!!.findViewById(R.id.widget_weather_temperature)
        tvTemperaturemin = rootView!!.findViewById(R.id.tv_temperature_min)
        tvConditionString = rootView!!.findViewById(R.id.tv_condition_string)
        ivRefresh = rootView!!.findViewById(R.id.widget_weather_refresh)
        ivWeatherIcon = rootView!!.findViewById(R.id.widget_weather_icon)
        tvCityName = rootView!!.findViewById(R.id.widget_weather_city_title)
        tvAirQuality = rootView!!.findViewById(R.id.twidget_weather_air_quality)
        tvRefreshClock = rootView!!.findViewById(R.id.tv_refresh_clock)
        tvRefreshData = rootView!!.findViewById(R.id.tv_refresh_data)
        tvRefresh = rootView!!.findViewById(R.id.tv_refresh)
        tvOutSideTemprature = rootView!!.findViewById(R.id.tv_out_side_temprature)
        tvOutSideText = rootView!!.findViewById(R.id.tv_out_side_text)
        rlNotConnectBg = rootView!!.findViewById(R.id.rl_weather_not_connected_bg)
        tvBlueLinkNotConnect = rootView!!.findViewById(R.id.tv_bluelink_not_connect)
        llHttpNotConnect = rootView!!.findViewById(R.id.ll_http_not_connect)
        tvConnecting = rootView!!.findViewById(R.id.tv_connecting)
        tvOutSideTemprature!!.text =
            mContext.resources.getString(R.string.widget_weather_not_http_connect_text) + " " + mContext.resources.getString(R.string.widget_weather_temperature_C)
        try {
            if (Air.getInstance() != null) {
                LogUtils.d(TAG, "initView() -> Air.getInstance().controlTemperature(true)!")
                Air.getInstance().controlTemperature(true)
            }
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
        rlWeatherBg!!.setOnLongClickListener { view ->
            val intent = Intent(mContext, WidgetSlidingChoose::class.java)
            LauncherUtils.startActivityAsCurrentUser(mContext, intent, true)
            true
        }
        rlWeatherBg!!.setOnClickListener { view ->
            if (LauncherUtils.isDelayTimeOut(mlClickLastTime, MyGridViewAdapter.LONG_PRESS_TIME_OUT)) {
                mRunnableClickEvent!!.run()
            } else {
                LogUtils.w(TAG, "rlWeatherBg -> OnClickListener -> isDelayTimeOut -> false!")
            }
        }
        ivRefresh!!.setOnClickListener { view ->
            startGetWeatherInfo()
        }
    }

    override fun getView(): View? = rootView

    override fun onUpWeatherView(bean: LauncherWidgetWeatherBean) {
        LogUtils.d(TAG, "onUpWeatherView()")
        val wifiStatus = bean.wifiStatus
        LogUtils.i(TAG, "onUpWeatherView() wifiStatus == $wifiStatus")
        getCurrentTime()
        tvRefreshData!!.text = "$year.$month.$day"
        if (hour >= 0 && hour < 10) {
            strHour = "0$hour"
        } else {
            strHour = hour.toString()
        }
        if (minute >= 0 && minute < 10) {
            strMinute = "0$minute"
        } else {
            strMinute = minute.toString()
        }
        tvRefreshClock!!.text = "$strHour:$strMinute"
        if (wifiStatus != null && "" != wifiStatus) {
            if (wifiStatus == NetworkInfo.State.CONNECTED.toString() && !newworkConnectStatus) {
                LogUtils.d(TAG, "onUpWeatherView() isWifiConnected")
                newworkConnectStatus = true
                startGetWeatherInfo()
            } else if (wifiStatus == NetworkInfo.State.CONNECTING.toString()) {
                LogUtils.d(TAG, "onUpWeatherView() isWifiConnecting")
                if (!newworkConnectStatus) {
                    tvConnecting!!.setText(R.string.widget_weather_connecting_text)
                    tvConnecting!!.visibility = View.VISIBLE
                    mbAlreadyUpdate = false
                }
            } else if (wifiStatus == NetworkInfo.State.DISCONNECTED.toString()) {
                LogUtils.d(TAG, "onUpWeatherView() isWifiDisConnected")
                tvConnecting!!.visibility = View.GONE
                newworkConnectStatus = false
                mbAlreadyUpdate = false
                LogUtils.d(TAG, "WiFi isdifconnected, refresh outsid mTemperature , mTemperature == $mTemperature")
                rlConnectedBg!!.visibility = View.GONE
                rlNotConnectBg!!.visibility = View.VISIBLE
                if (mTemperature < -100.0) {
                    tvOutSideTemprature!!.text = "——" + mContext.resources.getString(R.string.widget_weather_temperature_C)
                } else {
                    tvOutSideTemprature!!.text = Math.floor(mTemperature).toInt().toString() + " " + mContext.resources.getString(R.string.widget_weather_temperature_C)
                }
            }
        }
        LauncherPresenter.getInstance(mContext)!!.updateBlStatus()
        if (!LauncherPresenter.getInstance(mContext)!!.isBluelinkActivation() && LauncherUtils.isHighConfigurationCar()) {
            LogUtils.w(TAG, "onUpWeatherView(...) -> isBluelinkActivation() == false! return!")
            if (mHandler != null) {
                mHandler!!.removeCallbacks(mRunnableGetWeatherInfo)
            }
            return
        }
        val bundle = bean.bundle
        if (bundle == null) {
            LogUtils.w(TAG, "onUpWeatherView() -> bundle == null! return!")
            return
        }
        mbAlreadyUpdate = true
        val maxTemperature = bundle.getInt("com.hkmc.extras.weather.max_temperature", 0)
        val airQuality = bundle.getInt(Constant.Intent.Key.WEATHER_OF_PM_NUM, 0)
        weather_condition_string = bundle.getString("com.hkmc.extras.weather.weather_condition_string")
        val cityName = bundle.getString(Constant.Intent.Key.WEATHER_OF_CITY)
        val currentTemperature = bundle.getString("com.hkmc.extras.weather.current_temperature")
        val wind = bundle.getInt("com.hkmc.extras.weather.wind", 0)
        val weatherCondition = bundle.getInt("com.hkmc.extras.weather.weather_condition", 0)
        val minTemperature = bundle.getInt("com.hkmc.extras.weather.min_temperature", 0)
        val airQualityLevel = bundle.getInt("com.hkmc.extras.weather.air_quality_level", 0)
        val weatherName = bundle.getString("com.hkmc.extras.weather.weather_name")
        LogUtils.d(TAG, "max_temperature == $maxTemperature")
        LogUtils.d(TAG, "air_quality == $airQuality")
        LogUtils.d(TAG, "weather_condition_string == $weather_condition_string")
        LogUtils.d(TAG, "city_name == $cityName")
        LogUtils.d(TAG, "current_temperature == $currentTemperature")
        LogUtils.d(TAG, "wind == $wind")
        LogUtils.d(TAG, "weather_condition == $weatherCondition")
        LogUtils.d(TAG, "min_temperature == $minTemperature")
        LogUtils.d(TAG, "air_quality_level == $airQualityLevel")
        LogUtils.d(TAG, "weather_name == $weatherName")
        if (airQuality in 1..50) {
            tvAirQuality!!.setBackgroundResource(R.drawable.air_quality_shape_fine)
            tvAirQuality!!.text = "$airQuality " + mContext.resources.getString(R.string.widget_weather_air_quality_fine)
        } else if (airQuality > 50 && airQuality <= 100) {
            tvAirQuality!!.setBackgroundResource(R.drawable.air_quality_shape_well)
            tvAirQuality!!.text = "$airQuality " + mContext.resources.getString(R.string.widget_weather_air_quality_well)
        } else if (airQuality > 100 && airQuality <= 150) {
            tvAirQuality!!.setBackgroundResource(R.drawable.air_quality_shape_little)
            tvAirQuality!!.text = "$airQuality " + mContext.resources.getString(R.string.widget_weather_air_quality_little)
        } else if (airQuality > 150 && airQuality <= 200) {
            tvAirQuality!!.setBackgroundResource(R.drawable.air_quality_shape_mid)
            tvAirQuality!!.text = "$airQuality " + mContext.resources.getString(R.string.widget_weather_air_quality_mid)
        } else {
            tvAirQuality!!.setBackgroundResource(R.drawable.air_quality_shape_hight)
            tvAirQuality!!.text = "$airQuality " + mContext.resources.getString(R.string.widget_weather_air_quality_high)
        }
        if (cityName != null && "" != cityName) {
            rlNotConnectBg!!.visibility = View.GONE
            rlConnectedBg!!.visibility = View.VISIBLE
            if (weatherCondition == 1) {
                rlConnectedBg!!.setBackgroundResource(R.drawable.widget_weather_sun_bg)
                ivWeatherIcon!!.setBackgroundResource(R.drawable.widget_weather_sun)
            } else if (weatherCondition == 2 || weatherCondition == 3) {
                rlConnectedBg!!.setBackgroundResource(R.drawable.widget_weather_cloudy_bg)
                ivWeatherIcon!!.setBackgroundResource(R.drawable.widget_weather_cloudy)
            } else if ((weatherCondition in 4..13) || weatherCondition == 20 || (weatherCondition in 22..26)) {
                rlConnectedBg!!.setBackgroundResource(R.drawable.widget_weather_rain_bg)
                ivWeatherIcon!!.setBackgroundResource(R.drawable.widget_weather_rain)
            } else if ((weatherCondition in 14..18) || (weatherCondition in 27..29)) {
                rlConnectedBg!!.setBackgroundResource(R.drawable.widget_weather_snow_bg)
                ivWeatherIcon!!.setBackgroundResource(R.drawable.widget_weather_snow)
            } else if (weatherCondition == 19 || weatherCondition == 33) {
                rlConnectedBg!!.setBackgroundResource(R.drawable.widget_weather_fog_bg)
                ivWeatherIcon!!.setBackgroundResource(R.drawable.widget_weather_fog)
            } else if (weatherCondition == 21 || (weatherCondition in 30..32)) {
                rlConnectedBg!!.setBackgroundResource(R.drawable.widget_weather_sandstorm_bg)
                ivWeatherIcon!!.setBackgroundResource(R.drawable.widget_weather_sandstorm)
            } else if (weather_condition_string != null && weather_condition_string!!.contains("雨")) {
                rlConnectedBg!!.setBackgroundResource(R.drawable.widget_weather_rain_bg)
                ivWeatherIcon!!.setBackgroundResource(R.drawable.widget_weather_rain)
            } else if (weather_condition_string != null && weather_condition_string!!.contains("雪")) {
                rlConnectedBg!!.setBackgroundResource(R.drawable.widget_weather_snow_bg)
                ivWeatherIcon!!.setBackgroundResource(R.drawable.widget_weather_snow)
            }
            tvCityName!!.text = cityName
            var disTemperature = "--"
            if (currentTemperature != null) {
                try {
                    if (currentTemperature.contains(".")) {
                        disTemperature = currentTemperature.split("\\.".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()[0]
                    } else if (currentTemperature.contains("℃") && currentTemperature.length > 2) {
                        disTemperature = currentTemperature.substring(0, currentTemperature.length - 2)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            LogUtils.d(TAG, "disTemperature == $disTemperature")
            tvCurrentTemperature!!.text = disTemperature
            tvTemperaturemin!!.text = minTemperature.toString().trim() + "~" + maxTemperature.toString().trim()
            updateWeatherContent(tvConditionString, weather_condition_string)
        }
    }

    private fun updateWeatherContent(tvView: TextView?, strContent: String?) {
        if (tvView == null) {
            LogUtils.e(TAG, "updateWeatherContent() -> tvView == null!")
            return
        }
        var strRealTime = ""
        try {
            strRealTime = mContext.resources.getString(R.string.widget_weather_description)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        tvView.text = strRealTime + strContent!!.trim()
    }

    override fun onUpWeatherOutSide(temperature: Double) {
        mTemperature = temperature
        if (!LauncherPresenter.getInstance(mContext)!!.isBluelinkActivation() || !newworkConnectStatus || !mbAlreadyUpdate) {
            val iTemperature = Math.floor(mTemperature).toInt()
            LogUtils.i(TAG, "onUpWeatherOutSide() -> Showing MCU temperature! mTemperature == $temperature,Math.floor:$iTemperature")
            rlConnectedBg!!.visibility = View.GONE
            rlNotConnectBg!!.visibility = View.VISIBLE
            if (mTemperature < -100.0) {
                tvOutSideTemprature!!.text = "——" + mContext.resources.getString(R.string.widget_weather_temperature_C)
            } else {
                tvOutSideTemprature!!.text = "$iTemperature " + mContext.resources.getString(R.string.widget_weather_temperature_C)
            }
        }
    }

    private fun isShowDialog(): Boolean {
        if (!LauncherPresenter.getInstance(mContext)!!.updateBlStatusAndDialog(1006)) {
            LogUtils.w(TAG, "isShowBtDialog() == true! updateBlStatusAndDialog!")
            return true
        }
        if (BtPhoneProxy.getInstance().getCallState() || LauncherPresenter.getInstance(mContext)!!.getTmsCallState()) {
            StartActivityHelper.getInstance(mContext)!!.showCustomBtPhoneDialog()
            LogUtils.w(TAG, "isShowBtDialog() == true! showCustomBtPhoneDialog!")
            return true
        }
        return false
    }

    private fun startGetWeatherInfo() {
        miReqCount = 0
        if (mHandler != null) {
            mHandler!!.removeCallbacks(mRunnableGetWeatherInfo)
        }
        mRunnableGetWeatherInfo!!.run()
    }

    private fun sendWeatherBroad() {
        LogUtils.i(TAG, "sendWeatherBroad()")
        val wifiIntent = Intent(LauncherUtils.WIFI_STATUS_ACTION)
        mContext.sendBroadcast(wifiIntent)
    }

    private fun sendWeatherViewBroad() {
        LogUtils.d(TAG, "sendWeatherViewBroad()")
        val wifiIntent = Intent(LauncherUtils.WEATHER_VIEW_ACTION)
        mContext.sendBroadcast(wifiIntent)
    }

    private fun getCurrentTime() {
        val calendar = Calendar.getInstance()
        year = calendar.get(1)
        month = calendar.get(2) + 1
        day = calendar.get(5)
        hour = calendar.get(11)
        minute = calendar.get(12)
        LogUtils.d(TAG, "Calendar获取当前日期$year" + "年" + month + "月" + day + "日" + hour + ":" + minute)
    }

    companion object {
        private const val TAG = "WeatherWightView"
    }
}
