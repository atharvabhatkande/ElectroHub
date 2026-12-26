# Quick Start

From a fresh copy of the project to a running application with demo data, on Windows. Type all commands in **PowerShell**, in the project folder.

**In short**, if everything is installed: `setup.ps1`, `start.ps1`, `seed-demo.ps1` once, later only `start.ps1` and `stop.ps1`.

## 1. What you need

| Software | Version | Where |
|---|---|---|
| JDK | 21 or newer (tested with 21.0.11) | `https://adoptium.net` |
| PostgreSQL | Tested with 18. Only its programs are used | `https://www.postgresql.org/download/windows` |
| Node.js with npm | 22.22.2 or newer (tested with 26.15.0) | `https://nodejs.org` |

Maven is included in the project (`mvnw.cmd`). The scripts install no software and change no system settings.

**Java 21.** The scripts look at `JAVA_HOME` and in the usual folders, and take the lowest version from 21 on. An older Java in `PATH` does not matter. If yours is somewhere else:

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-21"
```

**PostgreSQL.** The demo starts an own, separate database server from the installed programs. It never uses port 5432, so your existing databases stay untouched. You need no
password and no configuration. If the programs are not in `C:\Program Files\PostgreSQL`:

```powershell
$env:POSTGRES_BIN = "C:\path\to\postgresql\bin"
```

## 2. Check the computer

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\setup.ps1 -CheckOnly
```

It names the programs it found, or says what is missing. `-ExecutionPolicy Bypass` allows the script for this one call only. If your PowerShell allows local scripts, `.\scripts\setup.ps1` is enough.

## 3. Set up (once)

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\setup.ps1
```

It builds the backend, installs the frontend packages and creates the demo database. This takes one to five minutes. Run it again after you have updated the project; it keeps your data.

## 4. Start

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start.ps1 -OpenBrowser
```

After about 20 seconds these addresses work:

| | |
|---|---|
| Service company and customers | `http://localhost:5173/login` |
| Provider staff | `http://localhost:5173/tenant/login` |
| Backend | `http://localhost:8080/electrohub/v1` |
| Swagger | `http://localhost:8080/electrohub/v1/swagger-ui/index.html` |

## 5. Fill the demo (once)

While the application runs:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\seed-demo.ps1
```

It creates two providers and accounts for all 15 roles through the normal API. A second run changes nothing.

## 6. Log in

Take an account from [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md). Good for the first time: `deeppatil@electrohub.com`, then `swapnilpatil@electrohub.com`. What to click is in [USER_MANUAL.md](USER_MANUAL.md).

## 7. Stop and start again

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\stop.ps1
```

It stops only the programs that `start.ps1` started. All data stays. Start again with step 4. After you restart Windows, step 4 is enough too.

## 8. Where is what?

Everything local is in one folder **outside the project and outside OneDrive**: `C:\Users\<you>\electrohub-local`.

| Folder | Content |
|---|---|
| `demo\database`, `demo\photos` | Demo database and meter photos |
| `demo\demo.env` | Demo settings: port, random database password, random JWT secret |
| `logs\backend.log` | Log of the backend **and the printed emails** |
| `logs\frontend.log`, `logs\database.log` | The other logs |

For another place set `ELECTROHUB_HOME` before **every** script call.

**OneDrive:** the project may stay where it is. `frontend\node_modules` and `target` contain many small files, so pause the synchronisation during the setup. Do not put database backups or meter photos into OneDrive.

## 9. Emails and invitations

No email is sent. The backend prints it in the log. Show the last invitation:

```powershell
Select-String -Path "$env:USERPROFILE\electrohub-local\logs\backend.log" -Pattern "Invitation Link" -Context 0,6 | Select-Object -Last 1
```

Log out, open the link from the text, and enter the same email and the code. The code works once and for 50 minutes. The file is written new at every start.

## 10. Delete the demo

**This deletes the demo database, its photos and settings for ever.** It asks you to type `DELETE DEMO`, works only on the folder of the demo, and never touches your own database.

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\stop.ps1
```

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\reset-demo.ps1
```

Then repeat steps 3, 4 and 5. To keep a copy first: stop the application and copy the folder `electrohub-local\demo`.

## 11. Use your own database

The demo does not need this. **If the database already contains data, make a backup and read section 9 of [PROJECT_STATUS.md](PROJECT_STATUS.md) first:** the application updates all schemas when it starts.

1. Create an empty database, for example `electricity`.
2. Copy `.env.example` to `.env` and fill in the values. The file explains each one. Git ignores `.env`.

   ```powershell
   Copy-Item .env.example .env
   ```

3. Start with your settings:

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\scripts\start.ps1 -UseMyDatabase
   ```

4. Log in with your `ADMIN_EMAIL` and `ADMIN_PASSWORD`, then remove both lines from `.env`.

`seed-demo.ps1` and `reset-demo.ps1` refuse to work with your own database.

## 12. Without the scripts

This uses your own database and `.env` (section 11). First terminal:

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\ms-21.0.11"
```

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Second terminal:

```powershell
cd frontend
```

```powershell
npm ci
```

```powershell
npm run dev
```

Stop both with `Ctrl+C`. Emails are printed in the first terminal.

## 13. Troubleshooting

| You see | Reason and solution |
|---|---|
| "running scripts is disabled on this system" | Use the long form with `powershell -ExecutionPolicy Bypass -File ...` |
| "No JDK 21 or newer was found", `release version 21 not supported`, `UnsupportedClassVersionError` | An old Java is used. Install JDK 21 or set `JAVA_HOME` to it |
| "PostgreSQL was not found" | Install it or set `POSTGRES_BIN` |
| "The demo database did not start" | Read `logs\database.log` |
| `Connection refused`, `password authentication failed` (own database) | Is the Windows service of PostgreSQL running? Check `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` in `.env` |
| "Port 8080 is needed ..." (or 5173) | The message names the program. Run `stop.ps1`, or close that program yourself. The ports are fixed |
| "These values are missing in .env", `Could not resolve placeholder 'DB_URL'` | Fill in `.env`. Without the scripts also check the profile `local` |
| `key byte array is ... bits` | `JWT_SECRET` needs at least 32 characters |
| "npm ci failed" | Close editors and programs that use `frontend\node_modules`, pause OneDrive, and run `setup.ps1` again |
| "The frontend packages are missing" | Run `setup.ps1` |
| "The backend did not start" | The script shows the important lines. The complete text is in `logs\backend.log`; read the **last** `Caused by` |
| "these tenant schemas could not be updated: [...]" | Old data of this provider breaks a new rule. Nothing was changed. Follow "Recovery" in [PROJECT_STATUS.md](PROJECT_STATUS.md), section 9 |
| "The server cannot be reached" in the browser | The backend is not running. Start it; the page recovers after "Try again" |
| `CORS` error in the browser console | Open `http://localhost:5173`, not `127.0.0.1` or another port. The backend allows only `FRONTEND_URL` |
| Login: "wrong, or the account is disabled" | Check email and password, and the login page: provider staff need `/tenant/login`. Is the demo filled (step 5)? |
| "This organisation ID is unknown" | After a reset the IDs are new. See [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md) |
| "Too many login attempts" | Wait 15 minutes, or stop and start the application |
| No invitation email | Nothing is sent locally. See section 9 |
| Photos cannot be saved or are missing | The folder of `PHOTO_DIRECTORY` must be writable. It is created with the first photo. If somebody deleted it, the old photos are lost, but readings and bills stay |
| "An earlier run stopped in the middle" (seed) | Section 10, then 3, 4 and 5 |

More about errors in the code: [PROJECT_EXPLANATION.md](PROJECT_EXPLANATION.md), section 13.
