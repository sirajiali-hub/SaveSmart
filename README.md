# SaveSmart

A savings goal app for university students in Kenya. Set a goal, such as fee balance, hostel rent or a laptop, record every deposit by M-PESA or cash, and see whether you are on track to reach it by the deadline.

Built in Kotlin with Jetpack Compose and a Room database, as my individual project for **BBT 3202 Mobile Application Development** at Strathmore University.

## Screenshots

| Goals | Goal detail | Savings | Insights |
|---|---|---|---|
| ![Goals](docs/goals.png) | ![Goal detail](docs/detail.png) | ![Savings](docs/savings.png) | ![Insights](docs/insights.png) |

## Why I built it

Most students save in small, irregular amounts: part of a HELB disbursement, pocket money from home, a weekend job. Without a plan, the money gets spent before the fee or rent deadline arrives. SaveSmart turns each target into a weekly amount and reminds you to save it.

## Features

**Goals tab**
* Total saved across all goals, with "This month" and "Still to save" summaries
* Active goals sorted by deadline, each with a progress bar, amount saved and percentage
* A saving tip for HELB days

**Goal detail**
* Progress ring with the percentage saved
* Remaining amount, weeks left and the weekly amount needed to finish on time
* Add savings with amount, method (M-PESA or cash) and a note
* Full savings history for the goal

**New goal**
* Quick picks: Fee balance, Hostel rent, Attachment fare, Laptop
* Target amount, deadline and any amount already saved
* Reminder choice: Daily, Weekly or HELB day
* Shows the weekly amount needed before you create the goal

**Savings tab**
* Every deposit across all goals, newest first
* Totals split by M-PESA and cash
* Filter by goal

**Insights tab**
* Amount saved this month compared with last month
* Bar chart of the last 6 months
* Overall progress across all goals
* Each goal marked Done, On track, Behind or Overdue, based on your average weekly saving over the last 4 weeks compared with what you need per week

**Profile tab**
* Reminder settings explained
* Practical saving tips for students

**Reminders**
* The app checks your goals every evening at 7 pm and sends a notification when a saving is due

## How it works

| Part | Details |
|---|---|
| Language | Kotlin |
| Interface | Jetpack Compose, Material 3, floating tab bar with animated transitions |
| Database | Room (SQLite), two tables: `goals` and `deposits` |
| Live updates | Room queries return Kotlin Flows, so every screen updates as soon as a deposit is saved |
| Reminders | Daily background check at 7 pm with Android notifications |
| Privacy | All data stays on the phone. No account, no internet needed |

**Database design**

* `goals`: id, name, target, deadline, reminder
* `deposits`: id, goalId, amount, date, note, method

Each deposit belongs to one goal. Deleting a goal deletes its deposits too.

## Project structure

```
app/src/main/java/com/example/savesmart/
  MainActivity.kt   app entry point, tab bar and navigation
  Screens.kt        Goals, Goal detail and New goal screens
  Tabs.kt           Savings, Insights and Profile tabs
  Data.kt           Room tables, queries and database
  Goal.kt           goal model used by the screens
  Reminders.kt      daily reminder check and notifications
  ui/theme/         colours and typography
```

## Try it

**Install on your phone**
1. Download `app-debug.apk` from the [Releases](../../releases) page.
2. Open the file on your Android phone and allow installing from that source when asked.

**Run from the code**
1. Clone this repository.
2. Open the folder in Android Studio.
3. Press Run with an emulator or a phone connected.

Needs Android 8.0 or newer.

## What I would add next

* M-PESA statement import, so deposits are recorded automatically
* Shared goals for group contributions, such as a class trip
* Backup to Google Drive

## Author

**Siraj Barre Ali**
Nairobi, Kenya
[LinkedIn](https://linkedin.com/in/s-barre-ali-798a642b8)
