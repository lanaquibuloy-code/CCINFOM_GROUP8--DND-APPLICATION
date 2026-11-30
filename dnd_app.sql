DROP DATABASE IF EXISTS dnd_app;
CREATE DATABASE IF NOT EXISTS dnd_App;
USE dnd_app;

CREATE TABLE `User` ( 
		user_id INT auto_increment PRIMARY KEY,
        user_name VARCHAR(50) NOT NULL,
        user_password VARCHAR(255) NOT NULL,
        user_email  VARCHAR(50) NOT NULL,
        user_admin BOOLEAN NOT NULL DEFAULT FALSE
);

	CREATE TABLE `Reference` (
		rule_name VARCHAR(50) PRIMARY KEY,
		rule_category ENUM('Character', 'Spells', 'Gear'),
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
		campaign_id INT AUTO_INCREMENT PRIMARY KEY,
        campaign_name VARCHAR(50) NOT NULL,
        campaign_description TEXT,
        campaign_theme VARCHAR(50),
        campaign_setting VARCHAR(50),
        user_id INT NOT NULL,
        created_at DATE NOT NULL DEFAULT (CURRENT_DATE),
        FOREIGN KEY(user_id) REFERENCES User(user_id)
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
    user_id INT,
    created_date DATE NOT NULL DEFAULT(CURRENT_DATE),
    FOREIGN KEY (item_id) REFERENCES Item(item_id),
    FOREIGN KEY (user_id) REFERENCES `User` (user_id)
);     

CREATE TABLE Character_Campaign (
    character_id INT NOT NULL,
    campaign_id  INT NOT NULL,
    PRIMARY KEY (character_id, campaign_id),
    FOREIGN KEY (character_id) REFERENCES `Character`(character_id) ON DELETE CASCADE,
    FOREIGN KEY (campaign_id)  REFERENCES Campaign(campaign_id)     ON DELETE CASCADE
);   
