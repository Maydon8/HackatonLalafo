-- Характеристики жилья для ML-рекомендации цены. Коды совпадают со справочником (Catalog.java, ml/catalog.py).
ALTER TABLE listing
    ADD COLUMN district           VARCHAR(50) NOT NULL DEFAULT 'Center',
    ADD COLUMN property_type      VARCHAR(30) NOT NULL DEFAULT 'Apartment',
    ADD COLUMN rooms              INT         NOT NULL DEFAULT 1 CHECK (rooms >= 1),
    ADD COLUMN has_wifi           BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN has_parking        BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN has_ac             BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN property_condition VARCHAR(20) NOT NULL DEFAULT 'Good';

-- Старые объявления: русские названия городов -> коды справочника
UPDATE listing SET city = CASE lower(trim(city))
    WHEN 'бишкек' THEN 'Bishkek'
    WHEN 'ош' THEN 'Osh'
    WHEN 'каракол' THEN 'Karakol'
    WHEN 'чолпон-ата' THEN 'Cholpon-Ata'
    WHEN 'манас' THEN 'Manas'
    ELSE city END;
