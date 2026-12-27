package com.example.todolist

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast

class MainActivity : Activity() {
    private data class Todo(val text: String, var done: Boolean)

    private lateinit var input: EditText
    private lateinit var adapter: ArrayAdapter<String>
    private val todos = mutableListOf<Todo>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        input = findViewById(R.id.input)
        val listView = findViewById<ListView>(R.id.todo_list)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf<String>())
        listView.adapter = adapter
        load()
        render()

        findViewById<Button>(R.id.add_button).setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isEmpty()) {
                Toast.makeText(this, "请输入待办内容", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            todos.add(0, Todo(text, false))
            input.text.clear()
            render()
            save()
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            todos[position].done = !todos[position].done
            render()
            save()
        }

        listView.setOnItemLongClickListener { _, _, position, _ ->
            val removed = todos.removeAt(position)
            render()
            save()
            Toast.makeText(this, "已删除：${removed.text}", Toast.LENGTH_SHORT).show()
            true
        }
    }

    private fun render() {
        adapter.clear()
        adapter.addAll(todos.map { (if (it.done) "✓ " else "○ ") + it.text })
        adapter.notifyDataSetChanged()
    }

    private fun save() {
        val data = todos.joinToString("\u001E") { "${it.text}\u001F${if (it.done) 1 else 0}" }
        getSharedPreferences("todos", Context.MODE_PRIVATE)
            .edit()
            .putString("items", data)
            .apply()
    }

    private fun load() {
        val data = getSharedPreferences("todos", Context.MODE_PRIVATE)
            .getString("items", "") ?: ""
        if (data.isEmpty()) return
        todos.clear()
        data.split("\u001E").forEach { entry ->
            val parts = entry.split("\u001F", limit = 2)
            if (parts.size == 2 && parts[0].isNotEmpty()) {
                todos.add(Todo(parts[0], parts[1] == "1"))
            }
        }
    }
}
