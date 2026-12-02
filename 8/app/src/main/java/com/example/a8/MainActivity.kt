package com.example.a8

import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    private lateinit var dbrw: SQLiteDatabase
    private val items = ArrayList<String>()
    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val edCar = findViewById<EditText>(R.id.edCar)
        val edModel = findViewById<EditText>(R.id.edModel)
        val edYear = findViewById<EditText>(R.id.edYear)
        val edMoney = findViewById<EditText>(R.id.edMoney)

        val btnInsert = findViewById<Button>(R.id.btnInsert)
        val btnUpdate = findViewById<Button>(R.id.btnUpdate)
        val btnDelete = findViewById<Button>(R.id.btnDelete)
        val btnQuery = findViewById<Button>(R.id.btnQuery)

        val listView = findViewById<ListView>(R.id.listView)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
        listView.adapter = adapter
        dbrw = MyDBHelper(this).writableDatabase

        // 預設開啟時載入所有資料
        queryData()

        // 點擊 ListView 項目自動填入輸入框
        listView.setOnItemClickListener { _, _, position, _ ->
            val item = items[position]
            val parts = item.split("\t\t ")
            if (parts.size == 4) {
                edCar.setText(parts[0].replace("廠牌:", "").trim())
                edModel.setText(parts[1].replace("車型:", "").trim())
                edYear.setText(parts[2].replace("年份:", "").trim())
                edMoney.setText(parts[3].replace("價格:", "").trim())
            }
        }

        // 新增資料
        btnInsert.setOnClickListener {
            val car = edCar.text.toString().trim()
            val model = edModel.text.toString().trim()
            val year = edYear.text.toString().trim()
            val money = edMoney.text.toString().trim()

            if (car.isEmpty() || model.isEmpty() || year.isEmpty() || money.isEmpty()) {
                Toast.makeText(this, "欄位請勿留空", Toast.LENGTH_SHORT).show()
            } else {
                try {
                    dbrw.execSQL(
                        "INSERT INTO myTable(car, model, year, money) VALUES(?, ?, ?, ?)",
                        arrayOf(car, model, year, money)
                    )
                    Toast.makeText(this, "新增車輛廠牌:$car", Toast.LENGTH_SHORT).show()
                    edCar.text.clear()
                    edModel.text.clear()
                    edYear.text.clear()
                    edMoney.text.clear()
                    queryData() // 新增後自動更新列表
                } catch (e: Exception) {
                    Toast.makeText(this, "新增失敗:${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // 修改資料
        btnUpdate.setOnClickListener {
            val car = edCar.text.toString().trim()
            val model = edModel.text.toString().trim()
            val year = edYear.text.toString().trim()
            val money = edMoney.text.toString().trim()

            if (car.isEmpty() || model.isEmpty() || year.isEmpty() || money.isEmpty()) {
                Toast.makeText(this, "欄位請勿留空", Toast.LENGTH_SHORT).show()
            } else {
                try {
                    dbrw.execSQL(
                        "UPDATE myTable SET model = ?, year = ?, money = ? WHERE car LIKE ?",
                        arrayOf(model, year, money, car)
                    )
                    Toast.makeText(this, "更新車輛廠牌:$car", Toast.LENGTH_SHORT).show()
                    edCar.text.clear()
                    edModel.text.clear()
                    edYear.text.clear()
                    edMoney.text.clear()
                    queryData() // 修改後自動更新列表
                } catch (e: Exception) {
                    Toast.makeText(this, "更新失敗:${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // 刪除資料
        btnDelete.setOnClickListener {
            val car = edCar.text.toString().trim()

            if (car.isEmpty()) {
                Toast.makeText(this, "請輸入車子廠牌", Toast.LENGTH_SHORT).show()
            } else {
                try {
                    dbrw.execSQL(
                        "DELETE FROM myTable WHERE car LIKE ?",
                        arrayOf(car)
                    )
                    Toast.makeText(this, "刪除車輛廠牌:$car", Toast.LENGTH_SHORT).show()
                    edCar.text.clear()
                    edModel.text.clear()
                    edYear.text.clear()
                    edMoney.text.clear()
                    queryData() // 刪除後自動更新列表
                } catch (e: Exception) {
                    Toast.makeText(this, "刪除失敗:${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // 查詢資料
        btnQuery.setOnClickListener {
            val car = edCar.text.toString().trim()
            val count = queryData(car)
            Toast.makeText(this, "共有 $count 筆資料", Toast.LENGTH_SHORT).show()
        }
    }

    private fun queryData(carFilter: String = ""): Int {
        val cursor = if (carFilter.isEmpty()) {
            dbrw.rawQuery("SELECT * FROM myTable", null)
        } else {
            dbrw.rawQuery("SELECT * FROM myTable WHERE car LIKE ?", arrayOf(carFilter))
        }

        items.clear()
        val count = cursor.count
        if (cursor.moveToFirst()) {
            do {
                items.add("廠牌:${cursor.getString(0)}\t\t 車型:${cursor.getString(1)}\t\t 年份:${cursor.getString(2)}\t\t 價格:${cursor.getString(3)}")
            } while (cursor.moveToNext())
        }
        adapter.notifyDataSetChanged()
        cursor.close()
        return count
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::dbrw.isInitialized && dbrw.isOpen) {
            dbrw.close()
        }
    }
}
