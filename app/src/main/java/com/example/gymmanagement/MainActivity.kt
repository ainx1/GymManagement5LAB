package com.example.gymmanagement

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.gymmanagement.db.*
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private val registrationService = GymRegistrationService()
    private val memberList = mutableListOf<GymMember>()
    private lateinit var adapter: GymMemberAdapter
    private lateinit var db: AppDatabase

    private var currentTrainerId: Long? = null
    private var assignedTrainerName: String = "Не назначен"
    private var selectedBranch: String = "Не выбран"

    // Приёмник тренера (Лаба 4)
    private val trainerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val name = result.data?.getStringExtra("EXTRA_TRAINER_NAME") ?: ""
            val spec = result.data?.getStringExtra("EXTRA_TRAINER_SPEC") ?: ""

            // Сохраняем тренера в таблицу trainers в Room (Create / Read)
            var trainer = db.trainerDao().findByName(name)
            if (trainer == null) {
                val newId = db.trainerDao().insert(
                    TrainerEntity(
                        name = name,
                        specialization = spec
                    )
                )
                currentTrainerId = newId
            } else {
                currentTrainerId = trainer.id
            }

            assignedTrainerName = "$name ($spec)"
            Toast.makeText(this, "Выбран тренер: $assignedTrainerName (id: $currentTrainerId)", Toast.LENGTH_SHORT).show()
        }
        findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.nav_member
    }

    // Приёмник филиала (Лаба 4)
    private val branchLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedBranch = result.data?.getStringExtra("EXTRA_BRANCH_NAME") ?: "Не выбран"
            Toast.makeText(this, "Выбран филиал: $selectedBranch", Toast.LENGTH_SHORT).show()
        }
        findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.nav_member
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Инициализация базы данных Room (M1)
        db = AppDatabase.getDatabase(this)

        // Загрузка клиентов из SQLite через связь двух таблиц
        loadMembersFromDatabase()

        val rvMembers = findViewById<RecyclerView>(R.id.rvMembers)
        val btnAddMember = findViewById<Button>(R.id.btnAddMember)
        val btnStorage = findViewById<Button>(R.id.btnStorage)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        // Настройка адаптера: U2 (Редактировать) и D2 (Удалить)
        adapter = GymMemberAdapter(
            members = memberList,
            onEditClick = { position, member ->
                // U2: Редактирование записи в SQLite
                showMemberDialog(memberToEdit = member, position = position)
            },
            onDeleteClick = { position, member ->
                // D2: Удаление из SQLite (Delete)
                db.memberDao().deleteById(member.id)
                memberList.removeAt(position)
                adapter.notifyItemRemoved(position)
                Toast.makeText(this, "Клиент ${member.fullName} удалён из базы Room", Toast.LENGTH_SHORT).show()
            }
        )

        // Сетка 2 колонки (O1 + N2)
        rvMembers.layoutManager = GridLayoutManager(this, 2, RecyclerView.VERTICAL, false)
        rvMembers.adapter = adapter

        // C1: Добавление записи в SQLite
        btnAddMember.setOnClickListener {
            showMemberDialog(memberToEdit = null, position = null)
        }

        // Информация о базе данных
        btnStorage.text = "Инфо БД"
        btnStorage.setOnClickListener {
            showDatabaseInfoDialog()
        }

        // Навигация нижнего меню (Лаба 4)
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_member -> true
                R.id.nav_trainer -> {
                    val intent = Intent(this, TrainerActivity::class.java)
                    trainerLauncher.launch(intent)
                    true
                }
                R.id.nav_branch -> {
                    val intent = Intent(this, BranchActivity::class.java)
                    branchLauncher.launch(intent)
                    true
                }
                else -> false
            }
        }
    }

    // Чтение (Read) из Room: загружаем данные со связью с тренерами
    private fun loadMembersFromDatabase() {
        val records = db.memberDao().getAllMembersWithTrainer()
        if (records.isNotEmpty()) {
            memberList.clear()
            memberList.addAll(records.map { it.toGymMember() })
        } else {

            seedInitialDatabase()
        }
    }

    // Первичное наполнение
    private fun seedInitialDatabase() {
        // 1. Создаём двух тренеров в таблице trainers
        val trainer1Id = db.trainerDao().insert(
            TrainerEntity(
                name = "Алексеев",
                specialization = "Бокс"
            )
        )
        val trainer2Id = db.trainerDao().insert(
            TrainerEntity(
                name = "Измайлов",
                specialization = "Кроссфит"
            )
        )

        // 2. Создаём клиентов в таблице members со связью trainerId
        val initial = listOf(
            GymMemberEntity(
                fullName = "Иванов Иван",
                age = 25,
                phone = "+79991234567",
                durationMonths = 3,
                category = "Стандарт",
                discountPercent = 0,
                totalPrice = 7500.0,
                branch = "Центральный",
                trainerId = trainer1Id
            ),
            GymMemberEntity(
                fullName = "Смирнова Ольга",
                age = 62,
                phone = "+79991234567",
                durationMonths = 12,
                category = "Сеньор",
                discountPercent = 20,
                totalPrice = 24000.0,
                branch = "Северный",
                trainerId = trainer2Id
            ),
            GymMemberEntity(
                fullName = "Петров Алексей",
                age = 16,
                phone = "+79991234567",
                durationMonths = 1,
                category = "Юниор",
                discountPercent = 0,
                totalPrice = 2500.0,
                branch = "Южный",
                trainerId = trainer1Id
            )
        )

        for (m in initial) {
            db.memberDao().insert(m)
        }

        val updated = db.memberDao().getAllMembersWithTrainer()
        memberList.clear()
        memberList.addAll(updated.map { it.toGymMember() })
    }

    // Диалог для добавления (C1) и редактирования (U2)
    private fun showMemberDialog(memberToEdit: GymMember?, position: Int?) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_member, null)
        val etName = dialogView.findViewById<EditText>(R.id.etDialogName)
        val etAge = dialogView.findViewById<EditText>(R.id.etDialogAge)
        val etPhone = dialogView.findViewById<EditText>(R.id.etDialogPhone)
        val etMonths = dialogView.findViewById<EditText>(R.id.etDialogMonths)

        val isEditMode = memberToEdit != null
        if (isEditMode) {
            etName.setText(memberToEdit.fullName)
            etAge.setText(memberToEdit.age.toString())
            etPhone.setText(memberToEdit.phone)
            etMonths.setText(memberToEdit.durationMonths.toString())
        }

        AlertDialog.Builder(this)
            .setTitle(if (isEditMode) "Редактировать клиента" else "Добавить клиента")
            .setView(dialogView)
            .setPositiveButton(if (isEditMode) "Сохранить" else "Добавить") { _, _ ->
                val result = registrationService.registerMember(
                    nameInput = etName.text.toString(),
                    ageInput = etAge.text.toString(),
                    phoneInput = etPhone.text.toString(),
                    monthsInput = etMonths.text.toString()
                )

                when (result) {
                    is RegistrationResult.Success -> {
                        if (isEditMode && position != null) {
                            // UPDATE в SQLite: обновляем запись по ID
                            val entityToUpdate = GymMemberEntity(
                                id = memberToEdit.id,
                                fullName = result.member.fullName,
                                age = result.member.age,
                                phone = result.member.phone,
                                durationMonths = result.member.durationMonths,
                                category = result.member.category,
                                discountPercent = result.member.discountPercent,
                                totalPrice = result.member.totalPrice,
                                branch = memberToEdit.branch,
                                trainerId = memberToEdit.trainerId
                            )
                            db.memberDao().update(entityToUpdate)

                            // Обновляем список на экране
                            val updatedItem = memberToEdit.copy(
                                fullName = result.member.fullName,
                                age = result.member.age,
                                phone = result.member.phone,
                                durationMonths = result.member.durationMonths,
                                category = result.member.category,
                                discountPercent = result.member.discountPercent,
                                totalPrice = result.member.totalPrice
                            )
                            memberList[position] = updatedItem
                            adapter.notifyItemChanged(position)
                            Toast.makeText(this, "Запись обновлена в базе данных", Toast.LENGTH_SHORT).show()
                        } else {
                            // INSERT в SQLite: добавляем новую запись со связью на тренера
                            val newEntity = GymMemberEntity(
                                fullName = result.member.fullName,
                                age = result.member.age,
                                phone = result.member.phone,
                                durationMonths = result.member.durationMonths,
                                category = result.member.category,
                                discountPercent = result.member.discountPercent,
                                totalPrice = result.member.totalPrice,
                                branch = selectedBranch,
                                trainerId = currentTrainerId
                            )
                            val insertedId = db.memberDao().insert(newEntity)

                            val newMember = result.member.copy(
                                id = insertedId,
                                trainer = assignedTrainerName,
                                branch = selectedBranch,
                                trainerId = currentTrainerId
                            )
                            memberList.add(newMember)
                            adapter.notifyItemInserted(memberList.size - 1)
                            Toast.makeText(this, "Клиент добавлен в базу Room (id: $insertedId)", Toast.LENGTH_SHORT).show()
                        }
                    }
                    is RegistrationResult.Error -> {
                        Toast.makeText(this, result.errorMessage, Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // Информация о таблицах базы данных SQLite
    private fun showDatabaseInfoDialog() {
        val trainersCount = db.trainerDao().getAllTrainers().size
        val membersCount = db.memberDao().getAllMembersWithTrainer().size

        AlertDialog.Builder(this)
            .setTitle("Статус базы данных Room (M1)")
            .setMessage("""
                База данных: gym_room_database.db
                Движок: SQLite
                
                Таблица 'trainers': $trainersCount записей
                Таблица 'members': $membersCount записей
            """.trimIndent())
            .setPositiveButton("ОК", null)
            .setNeutralButton("Очистить базу") { _, _ ->
                db.memberDao().clearAll()
                memberList.clear()
                adapter.notifyDataSetChanged()
                Toast.makeText(this, "База данных очищена", Toast.LENGTH_SHORT).show()
            }
            .show()
    }
}