DROP DATABASE IF EXISTS dnd_app;
CREATE DATABASE dnd_app;
USE dnd_app;

CREATE TABLE `User` (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    user_name     VARCHAR(50)  NOT NULL UNIQUE,
    user_password VARCHAR(255) NOT NULL,   -- stores a SHA-256 hash, not the plain password
    user_email    VARCHAR(50)  NOT NULL
);

CREATE TABLE Reference (
    rule_name        VARCHAR(50) PRIMARY KEY,
    rule_category    ENUM('Character', 'Spells', 'Gear'),
    rule_description TEXT
);

CREATE TABLE Item (
    item_id   INT AUTO_INCREMENT PRIMARY KEY,
    item_name VARCHAR(50) NOT NULL,
    item_type ENUM('Weapon', 'Armor', 'Tools', 'Currency'),
    item_tier ENUM('Common', 'Uncommon', 'Rare', 'VeryRare', 'Legendary'),
    rule_name VARCHAR(50),
    FOREIGN KEY (rule_name) REFERENCES Reference(rule_name)
);

CREATE TABLE Campaign (
    campaign_id          INT AUTO_INCREMENT PRIMARY KEY,
    campaign_name        VARCHAR(50) NOT NULL,
    campaign_description TEXT,
    campaign_theme       VARCHAR(50),
    campaign_setting     VARCHAR(50),
    user_id              INT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES `User`(user_id)
);

CREATE TABLE `Character` (
    character_id      INT AUTO_INCREMENT PRIMARY KEY,
    character_name    VARCHAR(100) NOT NULL,
    character_species ENUM('Aasimar','Dragonborn','Dwarf','Elf','Gnome',
                           'Goliath','Halfling','Human','Orc','Tiefling'),
    character_class   ENUM('Barbarian','Bard','Cleric','Druid','Fighter','Monk',
                           'Paladin','Ranger','Rogue','Sorcerer','Warlock','Wizard'),
    character_level   INT,
    item_id           INT,
    FOREIGN KEY (item_id) REFERENCES Item(item_id)
);

-- Junction table: many characters <-> many campaigns
CREATE TABLE Character_Campaign (
    character_id INT NOT NULL,
    campaign_id  INT NOT NULL,
    PRIMARY KEY (character_id, campaign_id),
    FOREIGN KEY (character_id) REFERENCES `Character`(character_id) ON DELETE CASCADE,
    FOREIGN KEY (campaign_id)  REFERENCES Campaign(campaign_id)     ON DELETE CASCADE
);

-- Sample data. The app has no login: it uses the first row of `User` as the Dungeon Master.
INSERT INTO `User` (user_name, user_password, user_email)
VALUES ('dm_admin', SHA2('admin123', 256), 'admin@example.com');

INSERT INTO Reference VALUES
    ('Martial Weapons', 'Gear', 'Rules for martial weapon proficiency.'),
    ('Wizard Basics',   'Character', 'Core wizard class rules.'),
    ('Fireball',        'Spells', 'A 3rd-level evocation spell.');

INSERT INTO Item (item_name, item_type, item_tier, rule_name) VALUES
    ('Longsword', 'Weapon', 'Common', 'Martial Weapons'),
    ('Staff of Power', 'Weapon', 'VeryRare', 'Wizard Basics');

INSERT INTO Campaign (campaign_name, campaign_description, campaign_theme, campaign_setting, user_id)
VALUES ('Curse of Strahd', 'Gothic horror adventure.', 'Horror', 'Barovia', 1);

INSERT INTO `Character` (character_name, character_species, character_class, character_level, item_id)
VALUES ('Thorin', 'Dwarf', 'Fighter', 3, 1),
       ('Elara', 'Elf', 'Wizard', 5, 2);

INSERT INTO Character_Campaign VALUES (1, 1), (2, 1);
