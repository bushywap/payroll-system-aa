let currentTab = 'ALL';
            
            function switchCompTab(tab) {
                currentTab = tab;
                document.getElementById('btnTabAll').className = tab === 'ALL' ? 'btn-tab active-tab' : 'btn-tab inactive-tab';
                document.getElementById('btnTabFaculty').className = tab === 'FACULTY' ? 'btn-tab active-tab' : 'btn-tab inactive-tab';
                document.getElementById('btnTabNonFaculty').className = tab === 'NON-FACULTY' ? 'btn-tab active-tab' : 'btn-tab inactive-tab';
                filterEmployees();
            }
        
            function filterEmployees() {
                const query = document.getElementById('searchInput').value.toLowerCase();
                const rows = document.querySelectorAll('.emp-row');
                
                rows.forEach(row => {
                    const text = row.innerText.toLowerCase();
                    const empType = row.getAttribute('data-emp-type');
                    
                    const matchesSearch = text.includes(query);
                    const matchesTab = currentTab === 'ALL' || currentTab === empType;

                    row.style.display = (matchesSearch && matchesTab) ? '' : 'none';
                });
            }

            function openEditModal(btn) {
                document.getElementById('editEmpId').value = btn.getAttribute('data-id');
                document.getElementById('modEmpName').innerText = "Edit Profile: " + btn.getAttribute('data-name');
                
                const setVal = (id, val) => document.getElementById(id).value = (val && val !== 'null') ? val : '';
                
                // --- Updated for isFaculty ---
                // We check if the data attribute is "true" to check the checkbox
                const isFaculty = btn.getAttribute('data-faculty') === 'true';
                document.getElementById('editIsFaculty').checked = isFaculty;
                
                setVal('editBasic', btn.getAttribute('data-basic'));
                setVal('editHourly', btn.getAttribute('data-hourly'));
                
                setVal('editAdmin', btn.getAttribute('data-admin'));
                setVal('editHon', btn.getAttribute('data-hon'));
                setVal('editAllowance', btn.getAttribute('data-allowance'));
                setVal('editRelocation', btn.getAttribute('data-relocation'));
                
                setVal('editDemin', btn.getAttribute('data-demin'));
                setVal('editLong', btn.getAttribute('data-long'));
                setVal('editCashGift', btn.getAttribute('data-cash'));
                setVal('editIncentive', btn.getAttribute('data-inc'));
                
                document.getElementById('editCompModal').style.display = 'flex';
            }

            function closeEditModal() {
                document.getElementById('editCompModal').style.display = 'none';
            }

            async function saveCompensation() {
                const btn = document.getElementById('btnSaveComp');
                btn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Saving to Database...';
                btn.disabled = true;

                const params = new URLSearchParams();
                params.append('id', document.getElementById('editEmpId').value);
                
                // --- Send boolean value to backend ---
                params.append('isFaculty', document.getElementById('editIsFaculty').checked);
                
                if(document.getElementById('editBasic').value) params.append('basicSalary', document.getElementById('editBasic').value);
                if(document.getElementById('editHourly').value) params.append('hourlyRate', document.getElementById('editHourly').value);
                
                if(document.getElementById('editAdmin').value) params.append('adminPay', document.getElementById('editAdmin').value);
                if(document.getElementById('editHon').value) params.append('honorarium', document.getElementById('editHon').value);
                if(document.getElementById('editAllowance').value) params.append('allowance', document.getElementById('editAllowance').value);
                if(document.getElementById('editRelocation').value) params.append('relocationPay', document.getElementById('editRelocation').value);
                
                if(document.getElementById('editDemin').value) params.append('deMinimis', document.getElementById('editDemin').value);
                if(document.getElementById('editLong').value) params.append('longevity', document.getElementById('editLong').value);
                if(document.getElementById('editCashGift').value) params.append('cashGift', document.getElementById('editCashGift').value);
                if(document.getElementById('editIncentive').value) params.append('incentive', document.getElementById('editIncentive').value);

                try {
                    const response = await fetch('/payroll-system/api/employees/update-compensation', {
                        method: 'POST',
                        body: params
                    });
                    
                    if (!response.ok) throw new Error("Failed to update database.");
                    alert("Success! Compensation records have been permanently updated in the database.");
                    location.reload(); 
                } catch (error) {
                    alert(error.message);
                } finally {
                    btn.innerHTML = '<i class="fas fa-save"></i> Save Updates to Database';
                    btn.disabled = false;
                }
            }

            window.onclick = function(event) {
                const modal = document.getElementById('editCompModal');
                if (event.target === modal) {
                    closeEditModal();
                }
            }