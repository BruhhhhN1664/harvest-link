# HarvestLink

Android app (Java, Android Studio) for coordinating tomato harvests and orders between smallholder
growers and restaurant buyers in Bukidnon. Built from the HarvestLink final project proposal.

Stack: Java, Android 7.0+ (minSdk 24), Material Components, RecyclerView, Firebase Authentication,
Cloud Firestore (offline persistence is on by default), NotificationManager + AlarmManager, JUnit, Espresso.

## Set up (once)

1. Open https://console.firebase.google.com and create a project.
2. Add an **Android app** with package name `com.harvestlink.app`.
3. Download `google-services.json` and put it in the `app/` folder (next to `app/build.gradle`).
4. Build > Authentication > Sign-in method > enable **Email/Password**.
5. Build > Firestore Database > Create database. Then open the **Rules** tab and paste the contents of
   `firestore.rules` from this project, then Publish.
6. In Android Studio choose **File > Open** and pick this `HarvestLink` folder. Let Gradle sync, then Run.

## Create the administrator

1. Register a normal account in the app.
2. In the Firebase console open Firestore > `Users` > that user's document.
3. Change `role` to `admin` and `verified` to `true`. Log out and log in again.
4. The admin dashboard now shows **Admin: verify accounts and test data**.

## How it follows the proposal

| Proposal item | Where in the app |
| --- | --- |
| Registration/login with role selection | `LoginActivity`, `RegisterActivity` (grower or buyer) |
| Account verification (admin) | `AdminActivity`, unverified users cannot use the features |
| Grower: create, edit, remove listings (quantity, date, grade, price) | `MyListingsActivity`, `ListingFormActivity` |
| Buyer: browse and filter by quantity, date, grade | `BrowseActivity` |
| Order placement with proposed price | `ListingDetailActivity` |
| Order acceptance / counter-offer / real-time chat | `OrderDetailActivity`, `OrderChatActivity` |
| Agreed terms record (quantity, price/kg, delivery date, payment terms) | `OrderDetailActivity` (AGREED TERMS) |
| Order tracking and history | `OrdersActivity` (Active / History tabs) |
| In-app price reports and average | `PriceReportsActivity` |
| Harvest and delivery reminders | `Reminders`, `ReminderReceiver`, `NotificationsActivity` |
| Admin monitors test use, manages sample data | `AdminActivity` (counts, add/remove sample listings) |

Firestore collections: `Users`, `HarvestListings`, `Orders`, `OrderMessages`, `PriceReports`, `Notifications`.

Not included, as in the proposal: payments, logistics tracking, delivery, web or iOS versions,
price forecasting, other crops or areas, automated matching.

## Try it

1. Register one grower and one buyer account, then verify both from the admin account.
2. Grower: add a listing. Buyer: browse, open it, send an order request.
3. Grower: open the order and accept, decline or counter-offer. Buyer: accept the counter-offer.
4. Grower: mark the order delivered. Check Orders > History, Price Reports and Notifications.

## Tests

* Unit tests: `app/src/test/.../UtilTest.java` (right-click > Run).
* Espresso: `app/src/androidTest/.../LoginScreenTest.java` (run while signed out).
