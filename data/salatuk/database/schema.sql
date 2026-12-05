-- SalatukDB.db schema (SQLite user version 151)
-- Source: Salatuk 3.7.73 (com.masarat.salati), assets/databases/SalatukDB_v7.zip

CREATE TABLE [android_metadata] ([locale] TEXT)
CREATE TABLE cities (city_name TEXT, city_name_ar TEXT, city_name_fr TEXT, latitude REAL, longitude REAL, country_code TEXT, altitude INTEGER, timezone TEXT, utc_offset INTEGER, state_id TEXT, id INTEGER, calc_method TEXT)
CREATE TABLE "countries" (
	"country_code"	TEXT,
	"country_name"	TEXT,
	"country_continent"	TEXT,
	"country_languages"	TEXT,
	"country_name_ar"	TEXT,
	"country_name_fr"	TEXT
, calc_method TEXT)
CREATE TABLE day_events (id INT, month_index INTEGER, start_day INTEGER, end_day INTEGER, event_name_ar TEXT, event_name_en TEXT, event_name_fr TEXT)
CREATE TABLE prayer_events (id INT, prayer_index INTEGER, start_time INTEGER, end_time INTEGER, message_ar TEXT, message_en TEXT, message_fr TEXT, day_index INTEGER, priority INTEGER)
CREATE TABLE prayer_times_compare_libs (
    country_code TEXT,
    city_name TEXT,
    latitude REAL,
    longitude REAL,
    altitude REAL,
    timezone_offset REAL,
        
    calc_method_emb TEXT,
    fajr_emb TEXT,
    shoruk_emb TEXT,
    dhuhr_emb TEXT,
    asr_emb TEXT,
    maghrib_emb TEXT,
    ichaa_emb TEXT,

    calc_method_ext TEXT,
    fajr_ext TEXT,
    shoruk_ext TEXT,
    dhuhr_ext TEXT,
    asr_ext TEXT,
    maghrib_ext TEXT,
    ichaa_ext TEXT
)
CREATE TABLE [qibla] ([m] INT, [mn] TEXT, [c] INT, [b] DATETIME, [e] DATETIME, [fa] REAL, [ms] REAL, [mv] REAL, [is] REAL, [iv] REAL, [fm] REAL, [sm] REAL, [dm] REAL, [am] REAL, [mm] REAL, [im] REAL)
CREATE TABLE sqlite_sequence(name,seq)
CREATE TABLE [staticprayertimes] ([method] INT, [methodname] TEXT, [city] VARCHAR, [date] TEXT, [fajr] TEXT, [sunrise] TEXT, [dhuhr] TEXT, [asr] TEXT, [maghrib] TEXT, [isha] TEXT)
CREATE TABLE [timezone] ([zone_id] INT (1, 10), [abbreviation] VARCHAR (1, 6), [time_start] NUMERIC, [gmt_offset] INT, [dst] BOOLEAN)
CREATE TABLE [zone] ([zone_id] INT (1, 10) PRIMARY KEY, [country_code] VARCHAR (2, 2), [zone_name] VARCHAR (1, 40))
