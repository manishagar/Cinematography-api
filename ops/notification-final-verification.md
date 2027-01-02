# DEV verification
- Switch History to Templates repeatedly with history records present; no console exception.
- Open version history, restore as draft, authenticate and save; verify new version and audit.
- Open two editors; stale save must return 409.
- Stop all notification instances and execute J6 migration before restarting. Keep retention off during migration.
- Submit same UUID twice; second returns 409. Verify ledger persists after eligible queue cleanup. Never manually delete live queue rows to test.
- Verify OTP, MFA, recovery, login email and queue processing.
- Run PowerShell regression script with trusted TLS and both keys.
- Do not deploy until tests pass.
