package com.example.a9

data class MyObject(
    val name: String,
    val main: Main,
    val weather: List<Weather>
) {
    data class Main(
        val temp: Double,
        val humidity: Int
    )

    data class Weather(
        val main: String,
        val description: String,
        val icon: String
    )
}
