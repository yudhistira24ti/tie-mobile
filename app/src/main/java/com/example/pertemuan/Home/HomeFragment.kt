package com.example.pertemuan.Home

import android.content.Context.MODE_PRIVATE
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pertemuan.AuthActivity
import com.example.pertemuan.data.api.CatFactApiClient
import com.example.pertemuan.data.api.PhotoApiClient
import com.example.pertemuan.Home.pertemuan_2.SecondActivity
import com.example.pertemuan.Home.pertemuan_4.FourthActivity
import com.example.pertemuan.Home.pertemuan_6.FifthActivity
import com.example.pertemuan.Home.pertemuan_6.ProfileActivity
import com.example.pertemuan.Home.pertemuan_7.SevenActivity
import com.example.pertemuan.Home.pertemuan_10.NinthActivity
import com.example.pertemuan.Home.pertemuan_11.ElevenActivity
import com.example.pertemuan.Home.pertemuan_14.Pertemuan14Activity
import com.example.pertemuan.Home.photo.PhotoAdapter
import com.example.pertemuan.databinding.FragmentHomeBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Home"
        }

        val sharedPref = requireContext().getSharedPreferences("user_pref", MODE_PRIVATE)
        val savedUsername = sharedPref.getString("username", null)
        if (!savedUsername.isNullOrEmpty()) {
            binding.tvWelcomeUser.text = "Welcome, $savedUsername!"
        }

        // Button Click Listeners
        binding.btnToProfile.setOnClickListener {
            val intent = Intent(requireContext(), ProfileActivity::class.java)
            startActivity(intent)
        }

        binding.btnToSecond.setOnClickListener {
            val intent = Intent(requireContext(), SecondActivity::class.java)
            startActivity(intent)
        }

        binding.btnToFourth.setOnClickListener {
            val intent = Intent(requireContext(), FourthActivity::class.java)
            intent.putExtra("name", "Politeknik Caltex Riau")
            intent.putExtra("from", "Rumbai")
            intent.putExtra("age", 25)
            startActivity(intent)
        }

        binding.btnToFifth.setOnClickListener {
            val intent = Intent(requireContext(), FifthActivity::class.java)
            startActivity(intent)
        }

        binding.btnToSeven.setOnClickListener {
            val intent = Intent(requireContext(), SevenActivity::class.java)
            startActivity(intent)
        }

        binding.btnPertemuan9.setOnClickListener {
            startActivity(Intent(requireContext(), NinthActivity::class.java))
        }

        binding.btnPertemuan11.setOnClickListener {
            startActivity(Intent(requireContext(), ElevenActivity::class.java))
        }

        binding.btnPertemuan14.setOnClickListener {
            startActivity(Intent(requireContext(), Pertemuan14Activity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Konfirmasi Logout")
                .setMessage("Apakah Anda yakin ingin keluar?")
                .setPositiveButton("Ya") { dialog, _ ->
                    val editor = sharedPref.edit()
                    editor.clear()
                    editor.apply()

                    dialog.dismiss()

                    val intent = Intent(requireContext(), AuthActivity::class.java)
                    startActivity(intent)
                    requireActivity().finish()
                }
                .setNegativeButton("Tidak") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
        }

        binding.btnRefresh.setOnClickListener {
            loadCatFact()
        }

        loadCatFact()
        loadPhoto()
    }

    private fun loadCatFact() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = CatFactApiClient.apiService.getCatFact()
                _binding?.tvCatFact?.text = "\"${response.fact}\""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _binding?.tvCatFact?.text = "Gagal mengambil fakta kucing."
            }
        }
    }

    private fun loadPhoto() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val photos = PhotoApiClient.apiService.getPhotos()
                val b = _binding ?: return@launch

                /** List Tampil Vertical */
                b.rvGallery.layoutManager = LinearLayoutManager(requireContext())
                b.rvGallery.adapter = PhotoAdapter(photos)

                /** List Tampil Horizontal */
                // b.rvGallery.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)

                /** List Tampil Grid */
                // b.rvGallery.layoutManager = GridLayoutManager(requireContext(), 2)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                context?.let {
                    Toast.makeText(it, "Gagal memuat gambar", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}