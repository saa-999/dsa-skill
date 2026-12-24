# Appointment reminders

Clinics in Riyadh, Cairo and London use our calendar. Patients forget appointments, so we will send an SMS one hour before each one.

- The table `appointments` has `id`, `patient_id`, `clinic_id` and `starts_at` (a timestamp without a zone, as the clinic typed it).
- A job runs every minute on each of our two app servers. It selects the appointments with `starts_at` between now + 60 and now + 61 minutes
  and sends one SMS for each.
- If the SMS provider does not answer within 5 seconds, we send again, up to three times.
- Most appointments start on the full hour. At 09:00 there are about 5,000.
- We deploy several times a day. A deploy restarts both servers and takes about two minutes.
- Launch is in two weeks, for all clinics at once.
