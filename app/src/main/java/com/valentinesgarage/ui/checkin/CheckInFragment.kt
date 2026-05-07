package com.valentinesgarage.ui.checkin
 
import android.os.Bundle
import android.view.*
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.databinding.FragmentCheckInBinding
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
 
class CheckInFragment : Fragment() {
 
    private var _binding: FragmentCheckInBinding? = null
    private val binding get() = _binding!!
    private val truckViewModel: TruckViewModel by activityViewModels()
    private val authViewModel: AuthViewModel by activityViewModels()
 
    override fun onCreateView(inflater: LayoutInflater,
                              container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCheckInBinding.inflate(inflater, container, false)
        return binding.root
    }
 
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Populate condition spinner
        val conditions = arrayOf("Good", "Fair", "Poor")
        binding.spinnerCondition.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, conditions
        )
 
        binding.btnSubmitCheckIn.setOnClickListener { submitCheckIn() }
 
        truckViewModel.checkInState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.btnSubmitCheckIn.isEnabled = false
                is Resource.Success -> {
                    binding.btnSubmitCheckIn.isEnabled = true
                    Snackbar.make(binding.root,
                        "Truck checked in successfully!", Snackbar.LENGTH_SHORT).show()
                    findNavController().navigateUp()
                }
                is Resource.Error -> {
                    binding.btnSubmitCheckIn.isEnabled = true
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }
 
    private fun submitCheckIn() {
        val plate = binding.etTruckPlate.text.toString().trim()
        val driver = binding.etDriverName.text.toString().trim()
        val kmStr = binding.etKilometers.text.toString().trim()
        val conditionNotes = binding.etConditionNotes.text.toString().trim()
 
        if (plate.isEmpty() || driver.isEmpty() || kmStr.isEmpty()) {
            Snackbar.make(binding.root, "Please fill all required fields",
                Snackbar.LENGTH_SHORT).show()
            return
        }
 
        val user = authViewModel.currentUser.value
        val checkIn = TruckCheckIn(
            truckPlate = plate.uppercase(),
            driverName = driver,
            kmDriven = kmStr.toLongOrNull() ?: 0L,
            condition = binding.spinnerCondition.selectedItem.toString(),
            conditionNotes = conditionNotes,
            checkedInBy = user?.uid ?: "",
            checkedInByName = user?.name ?: "Unknown"
        )
        truckViewModel.checkInTruck(checkIn)
    }
 
    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}