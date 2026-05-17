package com.example.nammaplatform

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import android.speech.tts.TextToSpeech
import org.json.JSONObject
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var trainInfo: TextView
    private lateinit var statusText: TextView
    private lateinit var timeText: TextView
    private lateinit var platformText: TextView
    private lateinit var coachLayout: LinearLayout
    private lateinit var tts: TextToSpeech

    private lateinit var jsonObject: JSONObject
    private lateinit var delayText: TextView
    private var currentCoach = ""
    private var currentPlatform = ""
    private var currentTrainName = ""
    private var currentTrainNumber = ""

    private var isKannada = false
    private var selectedStation = ""
    private var selectedTrainIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        trainInfo = findViewById(R.id.trainInfo)
        statusText = findViewById(R.id.statusText)
        timeText = findViewById(R.id.timeText)
        platformText = findViewById(R.id.platformText)
        coachLayout = findViewById(R.id.coachLayout)

        val stationSpinner = findViewById<Spinner>(R.id.stationSpinner)
        val trainSpinner = findViewById<Spinner>(R.id.trainSpinner)
        val audioButton = findViewById<Button>(R.id.audioButton)
        val languageSwitch = findViewById<Switch>(R.id.languageSwitch)
        delayText = findViewById(R.id.delayText)
        val jsonString = loadJSONFromAssets()
        if (jsonString == null) {
            Toast.makeText(this, "Error loading data", Toast.LENGTH_LONG).show()
            return
        }
        jsonObject = JSONObject(jsonString)

        tts = TextToSpeech(this) {}

        languageSwitch.setOnCheckedChangeListener { _, isChecked ->
            isKannada = isChecked
            if (selectedStation.isNotEmpty()) {
                updateTrainUI(selectedStation, selectedTrainIndex)
            }
        }

        val stationList = getStationNames()
        stationSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            stationList
        )

        stationSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedStation = stationList[position]
                loadTrains(selectedStation, trainSpinner)
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        audioButton.setOnClickListener {

            val spokenNumber = formatTrainNumberForSpeech(currentTrainNumber)

            // Get delay
            val stations = jsonObject.getJSONArray("stations")
            var delay = 0

            for (i in 0 until stations.length()) {
                val station = stations.getJSONObject(i)
                if (station.getString("name") == selectedStation) {
                    val train = station.getJSONArray("trains").getJSONObject(selectedTrainIndex)
                    delay = train.optInt("delay time", 0)
                    break
                }
            }

            val delayPart = if (delay > 0) {
                if (isKannada) "ಈ ರೈಲು $delay ನಿಮಿಷ ತಡವಾಗಿದೆ."
                else "This train is delayed by $delay minutes."
            } else ""

            val message = if (isKannada) {
                tts.language = Locale("kn", "IN")
                "ರೈಲು ಸಂಖ್ಯೆ $spokenNumber, $currentTrainName ಪ್ಲಾಟ್‌ಫಾರ್ಮ್ $currentPlatform ನಲ್ಲಿ ಬರುತ್ತದೆ. $delayPart $currentCoach ಡಬ್ಬಿ ಇಲ್ಲಿ ನಿಲ್ಲುತ್ತದೆ"
            } else {
                tts.language = Locale.ENGLISH
                "Train number $spokenNumber, $currentTrainName will arrive on platform $currentPlatform. $delayPart $currentCoach coach will stop here"
            }

            tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    private fun loadJSONFromAssets(): String? {
        return try {
            val inputStream = assets.open("train_data.json")
            val buffer = ByteArray(inputStream.available())
            inputStream.read(buffer)
            inputStream.close()
            String(buffer)
        } catch (e: Exception) {
            null
        }
    }

    private fun getStationNames(): List<String> {
        val stations = jsonObject.getJSONArray("stations")
        return List(stations.length()) {
            stations.getJSONObject(it).getString("name")
        }
    }

    private fun loadTrains(selectedStation: String, trainSpinner: Spinner) {
        val stations = jsonObject.getJSONArray("stations")
        val trainList = mutableListOf<String>()

        for (i in 0 until stations.length()) {
            val station = stations.getJSONObject(i)
            if (station.getString("name") == selectedStation) {

                val trains = station.getJSONArray("trains")
                for (j in 0 until trains.length()) {
                    val train = trains.getJSONObject(j)
                    trainList.add("${train.getString("train_no")} - ${train.getString("train_name")}")
                }
                break
            }
        }

        trainSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            trainList
        )

        trainSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedTrainIndex = position
                updateTrainUI(selectedStation, position)
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun updateTrainUI(selectedStation: String, trainIndex: Int) {
        val stations = jsonObject.getJSONArray("stations")

        for (i in 0 until stations.length()) {
            val station = stations.getJSONObject(i)

            if (station.getString("name") == selectedStation) {

                val train = station.getJSONArray("trains").getJSONObject(trainIndex)

                currentTrainName = train.getString("train_name")
                currentTrainNumber = train.getString("train_no")
                currentPlatform = train.getString("platform")

                val coachesArray = train.getJSONArray("coaches")
                val status = train.getString("status")
                val time = train.getString("time")

                platformText.text = currentPlatform

                trainInfo.text = if (isKannada) {
                    "ರೈಲು: $currentTrainName ($currentTrainNumber)"
                } else {
                    "Train: $currentTrainName ($currentTrainNumber)"
                }

                timeText.text = if (isKannada) "ಸಮಯ: $time" else "Time: $time"
                statusText.text = if (isKannada) "ಸ್ಥಿತಿ: $status" else "Status: $status"

                statusText.setTextColor(
                    if (status == "Delayed") 0xFFD32F2F.toInt()
                    else 0xFF4CAF50.toInt()
                )
                val delay = train.optInt("delay time", 0)

                delayText.text = if (status == "Delayed") {
                    if (isKannada) "ವಿಳಂಬ: $delay ನಿಮಿಷ" else "Delay: $delay min"
                } else {
                    ""
                }

                coachLayout.removeAllViews()

                val coachList = List(coachesArray.length()) {
                    coachesArray.getString(it)
                }

                currentCoach = coachList.first()

                coachList.forEach { coach ->
                    val tv = TextView(this)
                    tv.text = coach
                    tv.setPadding(40, 20, 40, 20)
                    tv.setBackgroundColor(getCoachColor(coach))

                    val params = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    params.setMargins(16, 0, 16, 0)

                    tv.layoutParams = params
                    coachLayout.addView(tv)
                }

                break
            }
        }
    }

    private fun getCoachColor(coach: String): Int {
        return when {
            coach == "Engine" -> 0xFFE57373.toInt()
            coach == "General" -> 0xFF81C784.toInt()
            coach.startsWith("S") -> 0xFF64B5F6.toInt()
            coach.startsWith("A") -> 0xFFFFD54F.toInt()
            else -> 0xFFE0E0E0.toInt()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tts.stop()
        tts.shutdown()
    }
    private fun formatTrainNumberForSpeech(number: String): String {
        return number.toCharArray().joinToString(", ") { digit ->
            when (digit) {
                '0' -> if (isKannada) "ಶೂನ್ಯ" else "zero"
                '1' -> if (isKannada) "ಒಂದು" else "one"
                '2' -> if (isKannada) "ಎರಡು" else "two"
                '3' -> if (isKannada) "ಮೂರು" else "three"
                '4' -> if (isKannada) "ನಾಲ್ಕು" else "four"
                '5' -> if (isKannada) "ಐದು" else "five"
                '6' -> if (isKannada) "ಆರು" else "six"
                '7' -> if (isKannada) "ಏಳು" else "seven"
                '8' -> if (isKannada) "ಎಂಟು" else "eight"
                '9' -> if (isKannada) "ಒಂಬತ್ತು" else "nine"
                else -> digit.toString()
            }
        }
    }
}