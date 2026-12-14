# Glossary

The domain vocabulary of this repository (CONS-015). Code uses these terms and no synonym. Add a term in the same
change that introduces the concept.

| Term | Meaning | In the code |
|---|---|---|
| Establishment | A restaurant served by the chatbot; every other concept belongs to one | `EstablishmentId`, `EstablishmentInfo`, table `establishment` |
| Channel | The messaging channel a customer writes from (WhatsApp, Telegram, Messenger, web) | `Channel` |
| Channel user | The customer as identified by their channel (phone number, platform user id) | `channelUserId` |
| Session | One conversation thread between a channel user and an establishment | `SessionId`, `ConversationSession` |
| Reservation | A booking of one or more tables for a date, time and party size | `NewReservation`, `ReservationSummary`, table `restaurant_reservation` |
| Reservation reference | The short public code (8 characters) a customer uses to find or cancel a reservation | `ReservationReference` |
| Reservation name | The name the reservation is held under | `reservationName` |
| People count | The party size of a reservation | `peopleCount` |
| Table | A physical table with a number and a seat count | `Table`, table `restaurant_table` |
| Table merging | Joining up to three tables for one party, when the establishment allows it | `canMergeTables` (`allowTableMerging` in existing code is a listed deviation) |
| Reservation config | An establishment's booking rules: duration, merging, how far ahead | `ReservationConfig` |
| Reservation policy | The rule that accepts or rejects a reservation and picks its tables | `ReservationPolicy` |
| Capacity decision | The policy's outcome: accepted with tables, or rejected with a reason | `CapacityDecision`, `RejectionReason` |
| Opening slot | One opening period of a day (open time, close time) | `OpeningSlot`, `WeeklyOpeningHours` |
| Closure | An exceptional day on which the establishment is closed | `Closure`, table `restaurant_closure` |
| Menu | A set menu or formula, made of sections | `MenuSearchResult`, table `restaurant_menu` |
| Menu section | A part of a menu (starters, mains…) listing menu items | `MenuSectionResult` |
| Menu item | A dish or drink with a price, ingredients, allergens and dietary labels | `MenuItemSearchResult`, table `restaurant_menu_item` |
| Allergen | A regulated allergen code attached to a menu item | `allergenCodes`, table `restaurant_allergen` |
| Dietary restriction | A dietary label (vegetarian, vegan…) attached to a menu item | `dietaryRestrictionCodes` |
| Translations | The per-language texts of a name or description, keyed by language code | `nameTranslations`, `*_translations` columns |
