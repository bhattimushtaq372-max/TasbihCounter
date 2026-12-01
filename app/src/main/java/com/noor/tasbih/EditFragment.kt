package com.noor.tasbih

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.noor.tasbih.databinding.FragmentEditBinding

class EditFragment : Fragment() {
    private var _binding: FragmentEditBinding? = null
    private val binding get() = _binding!!
    private lateinit var all: MutableList<Saved>
    private lateinit var item: Saved

    companion object {
        fun of(id: Long) = EditFragment().apply { arguments = Bundle().apply { putLong("id", id) } }
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentEditBinding.inflate(i, c, false)
        return binding.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        val ctx = requireContext()
        all = Store.saved(ctx)
        item = all.firstOrNull { it.id == requireArguments().getLong("id") } ?: run {
            Toast.makeText(ctx, R.string.saved_tasbih_not_found, Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
            return
        }
        binding.etName.setText(item.name)
        binding.etTarget.setText(item.target.toString())
        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.btnPlus.setOnClickListener { if (item.count < item.target) item.count++; refresh() }
        binding.btnTap.setOnClickListener { if (item.count < item.target) item.count++; refresh() }
        binding.btnMinus.setOnClickListener { item.count = maxOf(0, item.count - 1); refresh() }
        binding.btnUpdate.setOnClickListener {
            read(); Store.saveSaved(ctx, all)
            Toast.makeText(ctx, R.string.updated, Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
        binding.btnResume.setOnClickListener {
            read(); Store.saveSaved(ctx, all)
            val zs = Store.zikrs(ctx)
            var idx = zs.indexOfFirst { it.name == item.name }
            if (idx < 0) { zs.add(Zikr(item.name, item.arabic, item.target)); idx = zs.size - 1 } else zs[idx].target = item.target
            Store.saveZikrs(ctx, zs)
            Session.zikr = idx; Session.count = item.count
            Session.persist(ctx)
            parentFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
            Toast.makeText(ctx, getString(R.string.continue_from_count, item.count), Toast.LENGTH_SHORT).show()
        }
        binding.btnDelete.setOnClickListener {
            MaterialAlertDialogBuilder(ctx).setTitle(R.string.delete_tasbih_title)
                .setMessage(getString(R.string.delete_saved_message, item.name, item.count))
                .setNegativeButton(R.string.dismiss, null)
                .setPositiveButton(R.string.confirm_delete) { _, _ ->
                    all.remove(item); Store.saveSaved(ctx, all); parentFragmentManager.popBackStack()
                }.show()
        }
        refresh()
    }

    private fun read() {
        item.name = binding.etName.text.toString().trim().ifEmpty { item.name }
        item.target = maxOf(1, binding.etTarget.text.toString().toIntOrNull() ?: item.target)
        item.count = minOf(item.count, item.target)
    }

    private fun refresh() {
        read()
        binding.tvArabic.text = item.arabic
        binding.tvCount.text = item.count.toString()
        binding.tvCountTarget.text = getString(R.string.count_out_of_target, item.target)
        binding.ring.max = item.target
        binding.ring.setProgressCompat(minOf(item.count, item.target), true)
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
