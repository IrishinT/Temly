UPDATE users
SET
first_name = INITCAP(SPLIT_PART(email, '@', 1)),
last_name  = INITCAP(SPLIT_PART(email, '@', 1))
WHERE first_name = '' OR first_name IS NULL;