package com.noor.tasbih

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.noor.tasbih.databinding.FragmentBirthdaysBinding
import com.noor.tasbih.databinding.ItemBirthdayBinding
import com.noor.tasbih.databinding.SheetAddBirthdayBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class BirthdaysFragment : Fragment() {
    private var _binding: FragmentBirthdaysBinding? = null
    private val binding get() = _binding!!
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentBirthdaysBinding.inflate(i, c, false)
        return binding.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        binding.list.layoutManager = LinearLayoutManager(requireContext())
        binding.btnAdd.setOnClickListener { add() }
        load()
    }

    private fun load() {
        val items = Store.bdays(requireContext()).sortedBy { Util.next(it).first }
        binding.tvEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        binding.list.adapter = Adapter(items)
    }

    private fun add() {
        val ctx = requireContext()
        val sheet = SheetAddBirthdayBinding.inflate(layoutInflater)
        val pickedDate = Calendar.getInstance()
        var hasPickedDate = false
        val dateFormat = SimpleDateFormat(getString(R.string.date_format_us), Locale.US)

        fun pickDate() {
            android.app.DatePickerDialog(
                ctx,
                { _, year, month, day ->
                    pickedDate.set(year, month, day)
                    sheet.tvDate.text = dateFormat.format(pickedDate.time)
                    hasPickedDate = true
                },
                pickedDate.get(Calendar.YEAR),
                pickedDate.get(Calendar.MONTH),
                pickedDate.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        sheet.dateField.setOnClickListener { pickDate() }
        sheet.tvDate.setOnClickListener { pickDate() }

        val dialog = BottomSheetDialog(ctx)
        dialog.setContentView(sheet.root)
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            dialog.window?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    hide(WindowInsetsCompat.Type.systemBars())
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
                window.setDimAmount(0.68f)
            }
        }
        sheet.btnCancel.setOnClickListener { dialog.dismiss() }
        sheet.btnSave.setOnClickListener {
            val name = sheet.etName.text.toString().trim()
            if (name.isEmpty()) {
                sheet.etName.error = getString(R.string.name_validation)
                return@setOnClickListener
            }
            if (!hasPickedDate) {
                Toast.makeText(ctx, R.string.choose_birthday_date, Toast.LENGTH_SHORT).show()
                pickDate()
                return@setOnClickListener
            }
            val birthday = Bday(
                System.currentTimeMillis(),
                name,
                pickedDate.get(Calendar.MONTH) + 1,
                pickedDate.get(Calendar.DAY_OF_MONTH)
            )
            val birthdays = Store.bdays(ctx)
            birthdays.add(birthday)
            Store.saveBdays(ctx, birthdays)
            dialog.dismiss()
            load()
            Toast.makeText(ctx, R.string.birthday_saved, Toast.LENGTH_SHORT).show()
            requestNotificationPermissionIfNeeded(ctx)
        }
        dialog.show()
    }

    private fun requestNotificationPermissionIfNeeded(ctx: android.content.Context) {
        if (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED ||
            Store.getBool(ctx, "notification_prompted")
        ) return
        Store.putBool(ctx, "notification_prompted", true)
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    inner class Adapter(private val items: List<Bday>) : RecyclerView.Adapter<Adapter.VH>() {
        inner class VH(val v: ItemBirthdayBinding) : RecyclerView.ViewHolder(v.root)

        override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(ItemBirthdayBinding.inflate(LayoutInflater.from(p.context), p, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, i: Int) {
            val x = items[i]
            val (days, date) = Util.next(x)
            h.v.tvAvatar.text = x.name.take(1).uppercase()
            h.v.tvName.text = x.name
            val dateLabel = SimpleDateFormat(getString(R.string.month_day_format), Locale.ENGLISH).format(date)
            val daysLabel = if (days == 0) getString(R.string.birthday_screen_today)
                else getString(R.string.birthday_days_left, days)
            h.v.tvSub.text = getString(
                R.string.birthday_subtitle_format,
                dateLabel,
                Hijri.format(requireContext(), date),
                daysLabel
            )
            h.v.btnDel.setOnClickListener {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.delete_birthday)
                    .setMessage(getString(R.string.delete_birthday_confirmation, x.name))
                    .setNegativeButton(R.string.dismiss, null)
                    .setPositiveButton(R.string.confirm_delete) { _, _ ->
                        val l = Store.bdays(requireContext()); l.removeAll { it.id == x.id }
                        Store.saveBdays(requireContext(), l); load()
                    }
                    .show()
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
