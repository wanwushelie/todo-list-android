package com.example.todolist

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private data class Todo(val id: Long, var text: String, var done: Boolean)

    private lateinit var input: EditText
    private lateinit var summary: TextView
    private lateinit var emptyView: TextView
    private lateinit var adapter: TodoAdapter
    private val todos = mutableListOf<Todo>()
    private var nextId = 1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        input = findViewById(R.id.input)
        summary = findViewById(R.id.summary)
        emptyView = findViewById(R.id.empty_view)
        val listView = findViewById<ListView>(R.id.todo_list)
        adapter = TodoAdapter()
        listView.adapter = adapter
        load()
        refresh()

        findViewById<Button>(R.id.add_button).setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isEmpty()) {
                Toast.makeText(this, "请输入待办内容", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            todos.add(0, Todo(nextId++, text, false))
            input.text.clear()
            refresh()
            save()
        }

        findViewById<Button>(R.id.clear_done_button).setOnClickListener {
            val before = todos.size
            todos.removeAll { it.done }
            val removed = before - todos.size
            Toast.makeText(
                this,
                if (removed == 0) "没有已完成的待办" else "已清除 $removed 项",
                Toast.LENGTH_SHORT
            ).show()
            refresh()
            save()
        }
    }

    private fun toggle(id: Long) {
        val item = todos.firstOrNull { it.id == id } ?: return
        item.done = !item.done
        refresh()
        save()
    }

    private fun remove(id: Long) {
        val item = todos.firstOrNull { it.id == id } ?: return
        todos.remove(item)
        Toast.makeText(this, "已删除：${item.text}", Toast.LENGTH_SHORT).show()
        refresh()
        save()
    }

    private fun edit(id: Long) {
        val item = todos.firstOrNull { it.id == id } ?: return
        val box = EditText(this).apply {
            setText(item.text)
            setSelection(item.text.length)
            setPadding(48, 16, 48, 16)
        }
        AlertDialog.Builder(this)
            .setTitle("编辑待办")
            .setView(box)
            .setPositiveButton("保存") { _, _ ->
                val text = box.text.toString().trim()
                if (text.isNotEmpty()) {
                    item.text = text
                    refresh()
                    save()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun refresh() {
        adapter.notifyDataSetChanged()
        val done = todos.count { it.done }
        val left = todos.size - done
        summary.text = "还剩 $left 项 · 已完成 $done 项"
        emptyView.visibility = if (todos.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun save() {
        val data = todos.joinToString("\u001E") { "${it.id}\u001F${it.text}\u001F${if (it.done) 1 else 0}" }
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
            val parts = entry.split("\u001F", limit = 3)
            if (parts.size == 3) {
                val id = parts[0].toLongOrNull() ?: return@forEach
                if (parts[1].isEmpty()) return@forEach
                todos.add(Todo(id, parts[1], parts[2] == "1"))
                if (id >= nextId) nextId = id + 1
            }
        }
    }

    private inner class TodoAdapter : ArrayAdapter<Todo>(this@MainActivity, R.layout.row_todo, todos) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: layoutInflater.inflate(R.layout.row_todo, parent, false)
            val item = getItem(position) ?: return view
            val doneButton = view.findViewById<Button>(R.id.todo_done)
            val textView = view.findViewById<TextView>(R.id.todo_text)
            val deleteButton = view.findViewById<Button>(R.id.todo_delete)

            val primary = resources.getColor(R.color.primary, theme)
            doneButton.text = if (item.done) "✓" else "○"
            doneButton.setBackgroundResource(
                if (item.done) R.drawable.bg_done_checked else R.drawable.bg_done
            )
            doneButton.setTextColor(if (item.done) Color.WHITE else primary)
            textView.text = item.text
            textView.setTextColor(
                resources.getColor(if (item.done) R.color.text_done else R.color.text, theme)
            )
            textView.paintFlags = if (item.done) {
                textView.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                textView.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }

            doneButton.setOnClickListener { toggle(item.id) }
            deleteButton.setOnClickListener { remove(item.id) }
            textView.setOnClickListener { edit(item.id) }
            return view
        }
    }
}
