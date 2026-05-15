package com.valentinesgarage.ui.checkout
 
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.snackbar.Snackbar
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.databinding.FragmentCheckOutBinding
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
 
class CheckOutFragment : Fragment() {
 
    private var _binding: FragmentCheckOutBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TruckViewModel by activityViewModels()
    private val args: CheckOutFragmentArgs by navArgs()
    private var currentCheckIn: TruckCheckIn? = null
 
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCheckOutBinding.inflate(inflater, container, false)
        return binding.root
    }
 
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupFuelSpinner()
        setupTextWatchers()
 
        binding.btnCompleteCheckOut.setOnClickListener { submitCheckOut() }
 
        viewModel.getCheckInById(args.jobCardId)
        viewModel.singleCheckIn.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> { /* Show loading if needed */ }
                is Resource.Success -> {
                    currentCheckIn = resource.data
                    displaySummary(resource.data)
                }
                is Resource.Error -> {
                    Snackbar.make(binding.root, resource.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
 
        viewModel.checkOutState.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> binding.btnCompleteCheckOut.isEnabled = false
                is Resource.Success -> {
                    binding.btnCompleteCheckOut.isEnabled = true
                    Snackbar.make(binding.root, "Job card closed successfully", Snackbar.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                }
                is Resource.Error -> {
                    binding.btnCompleteCheckOut.isEnabled = true
                    Snackbar.make(binding.root, resource.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }
 
    private fun setupFuelSpinner() {
        val fuelLevels = arrayOf("Empty", "Quarter", "Half", "Three-quarter", "Full")
        binding.spinnerFuelLevel.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            fuelLevels
        )
    }
 
    private fun setupTextWatchers() {
        binding.etCheckOutKm.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                binding.tilCheckOutKm.error = null
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }
 
    private fun displaySummary(checkIn: TruckCheckIn) {
        val summary = """
            Plate: ${checkIn.truckPlate}
            Driver: ${checkIn.driverName}
            Check-In KM: ${checkIn.kmDriven}
            Check-In Condition: ${checkIn.condition}
        """.trimIndent()
        binding.tvSummaryDetails.text = summary
    }
 
    private fun submitCheckOut() {
        val kmStr = binding.etCheckOutKm.text.toString().trim()
        val fuel = binding.spinnerFuelLevel.selectedItem.toString()
        val notes = binding.etCheckOutNotes.text.toString().trim()
 
        if (kmStr.isEmpty()) {
            binding.tilCheckOutKm.error = "KM is required"
            return
        }
 
        val km = kmStr.toLongOrNull()
        if (km == null || km < 0) {
            binding.tilCheckOutKm.error = "Enter a valid KM reading"
            return
        }
 
        currentCheckIn?.let {
            if (km < it.kmDriven) {
                binding.tilCheckOutKm.error = "Check-out KM cannot be less than check-in KM"
                return
            }
        }
 
        viewModel.updateCheckOut(args.jobCardId, km, fuel, notes)
    }
 
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}