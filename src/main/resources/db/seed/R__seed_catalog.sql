-- Datos semilla equivalentes al mock del frontend (mock-products.ts).
-- Migración repetible e idempotente; solo se carga con los locations que incluyan db/seed.

INSERT INTO category (id, slug, name) VALUES
    (md5('category:colonias')::uuid, 'colonias', 'Colonias'),
    (md5('category:cremas')::uuid, 'cremas', 'Cremas'),
    (md5('category:ropa')::uuid, 'ropa', 'Ropa')
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, name = EXCLUDED.name;

INSERT INTO product (id, slug, name, description, price, category_id, featured, created_at)
SELECT md5('product:' || p.slug)::uuid, p.slug, p.name, p.description, p.price, c.id, p.featured, p.created_at::timestamptz
FROM (VALUES
    ('rosa-nocturna', 'Rosa Nocturna', 'Eau de parfum floral con notas de rosa damascena, peonía y un fondo de almizcle suave. Una fragancia elegante y envolvente para el día a día.', 89::numeric, 'colonias', true, '2026-01-10 00:00:00+00'),
    ('brisa-de-verano', 'Brisa de Verano', 'Colonia fresca y cítrica con bergamota, coco y flores blancas. Ligera, ideal para los días cálidos.', 75::numeric, 'colonias', false, '2026-02-02 00:00:00+00'),
    ('vainilla-dorada', 'Vainilla Dorada', 'Fragancia cálida de vainilla, ámbar y sándalo. Dulce sin ser empalagosa, perfecta para las noches.', 95::numeric, 'colonias', true, '2026-03-15 00:00:00+00'),
    ('ambar-de-otono', 'Ámbar de Otoño', 'Eau de parfum amaderado con ámbar, canela y pimienta rosa. Una edición especial que vuelve pronto.', 85::numeric, 'colonias', false, '2026-01-20 00:00:00+00'),
    ('crema-hidratante-de-aloe', 'Crema Hidratante de Aloe', 'Crema ligera con aloe vera y manteca de karité que hidrata en profundidad sin sensación grasosa.', 45::numeric, 'cremas', true, '2026-01-05 00:00:00+00'),
    ('crema-corporal-karite', 'Crema Corporal Karité', 'Nutrición intensa para la piel seca con manteca de karité pura y un delicado aroma a almendras.', 55::numeric, 'cremas', false, '2026-02-12 00:00:00+00'),
    ('crema-facial-vitamina-c', 'Crema Facial Vitamina C', 'Crema facial iluminadora con vitamina C y ácido hialurónico. Ayuda a unificar el tono y suavizar la piel.', 69::numeric, 'cremas', true, '2026-03-01 00:00:00+00'),
    ('crema-de-manos-lavanda', 'Crema de Manos Lavanda', 'Crema de rápida absorción con lavanda y glicerina para manos suaves y perfumadas durante todo el día.', 29::numeric, 'cremas', false, '2026-02-20 00:00:00+00'),
    ('vestido-floral-midi', 'Vestido Floral Midi', 'Vestido midi de manga corta con estampado floral y cintura ceñida. Tejido fresco y liviano, ideal para primavera.', 129::numeric, 'ropa', true, '2026-03-10 00:00:00+00'),
    ('blusa-de-lino', 'Blusa de Lino', 'Blusa de lino con escote redondo y mangas ligeras. Un básico versátil que combina con todo.', 79::numeric, 'ropa', false, '2026-01-28 00:00:00+00'),
    ('falda-plisada', 'Falda Plisada', 'Falda plisada de largo midi con pretina elástica. Cómoda y femenina, disponible en tonos neutros.', 99::numeric, 'ropa', false, '2026-02-18 00:00:00+00'),
    ('cardigan-de-punto', 'Cardigan de Punto', 'Cardigan tejido a punto grueso con botones nacarados. Abrigador y suave, perfecto para las tardes frescas.', 119::numeric, 'ropa', true, '2026-03-20 00:00:00+00')
) AS p (slug, name, description, price, category_slug, featured, created_at)
JOIN category c ON c.slug = p.category_slug
ON CONFLICT (id) DO UPDATE SET slug = EXCLUDED.slug, name = EXCLUDED.name, description = EXCLUDED.description,
    price = EXCLUDED.price, category_id = EXCLUDED.category_id, featured = EXCLUDED.featured,
    created_at = EXCLUDED.created_at;

INSERT INTO product_image (product_id, position, url)
SELECT p.id, n - 1, '/images/products/' || p.slug || '-' || n || '.svg'
FROM product p CROSS JOIN generate_series(1, 2) AS n
WHERE p.slug IN ('rosa-nocturna', 'brisa-de-verano', 'vainilla-dorada', 'ambar-de-otono', 'crema-hidratante-de-aloe', 'crema-corporal-karite', 'crema-facial-vitamina-c', 'crema-de-manos-lavanda', 'vestido-floral-midi', 'blusa-de-lino', 'falda-plisada', 'cardigan-de-punto')
ON CONFLICT (product_id, position) DO UPDATE SET url = EXCLUDED.url;

INSERT INTO variant (id, product_id, kind, label, stock, color_hex, price_delta, position)
SELECT md5('variant:' || v.product_slug || ':' || v.label)::uuid, p.id, v.kind, v.label, v.stock, v.color_hex, v.price_delta, v.position
FROM (VALUES
    ('rosa-nocturna', 0, 'VOLUME', '50 ml', 8, NULL::varchar, NULL::numeric),
    ('rosa-nocturna', 1, 'VOLUME', '100 ml', 4, NULL::varchar, 40::numeric),
    ('brisa-de-verano', 0, 'VOLUME', '50 ml', 12, NULL::varchar, NULL::numeric),
    ('brisa-de-verano', 1, 'VOLUME', '100 ml', 6, NULL::varchar, 30::numeric),
    ('vainilla-dorada', 0, 'VOLUME', '100 ml', 5, NULL::varchar, NULL::numeric),
    ('ambar-de-otono', 0, 'VOLUME', '50 ml', 0, NULL::varchar, NULL::numeric),
    ('ambar-de-otono', 1, 'VOLUME', '100 ml', 0, NULL::varchar, NULL::numeric),
    ('crema-hidratante-de-aloe', 0, 'VOLUME', '120 ml', 10, NULL::varchar, NULL::numeric),
    ('crema-hidratante-de-aloe', 1, 'VOLUME', '250 ml', 5, NULL::varchar, 30::numeric),
    ('crema-corporal-karite', 0, 'VOLUME', '200 ml', 7, NULL::varchar, NULL::numeric),
    ('crema-facial-vitamina-c', 0, 'VOLUME', '50 ml', 6, NULL::varchar, NULL::numeric),
    ('crema-de-manos-lavanda', 0, 'VOLUME', '75 ml', 15, NULL::varchar, NULL::numeric),
    ('vestido-floral-midi', 0, 'SIZE', 'S', 2, NULL::varchar, NULL::numeric),
    ('vestido-floral-midi', 1, 'SIZE', 'M', 3, NULL::varchar, NULL::numeric),
    ('vestido-floral-midi', 2, 'SIZE', 'L', 0, NULL::varchar, NULL::numeric),
    ('blusa-de-lino', 0, 'SIZE', 'S', 4, NULL::varchar, NULL::numeric),
    ('blusa-de-lino', 1, 'SIZE', 'M', 5, NULL::varchar, NULL::numeric),
    ('blusa-de-lino', 2, 'SIZE', 'L', 3, NULL::varchar, NULL::numeric),
    ('blusa-de-lino', 3, 'SIZE', 'XL', 0, NULL::varchar, NULL::numeric),
    ('falda-plisada', 0, 'SIZE', 'S', 3, NULL::varchar, NULL::numeric),
    ('falda-plisada', 1, 'SIZE', 'M', 2, NULL::varchar, NULL::numeric),
    ('cardigan-de-punto', 0, 'COLOR', 'Arena', 3, '#d8c3a5'::varchar, NULL::numeric),
    ('cardigan-de-punto', 1, 'COLOR', 'Terracota', 2, '#c26a4a'::varchar, NULL::numeric),
    ('cardigan-de-punto', 2, 'COLOR', 'Negro', 0, '#2b2b2b'::varchar, NULL::numeric)
) AS v (product_slug, position, kind, label, stock, color_hex, price_delta)
JOIN product p ON p.slug = v.product_slug
ON CONFLICT (id) DO UPDATE SET kind = EXCLUDED.kind, label = EXCLUDED.label, stock = EXCLUDED.stock,
    color_hex = EXCLUDED.color_hex, price_delta = EXCLUDED.price_delta, position = EXCLUDED.position;
