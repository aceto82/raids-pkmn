-- Gimnasios del Área Metropolitana de Bucaramanga (Bucaramanga, Piedecuesta y
-- Floridablanca). Completan el seed inicial (V2, solo Barrancabermeja) para poder
-- probar el filtro por cercanía en una segunda ciudad.
--
-- Origen de los datos: nombres y coordenadas extraídos de las fichas públicas de
-- PogoMap.Info (variables global_direct_link_*); direcciones aportadas manualmente
-- y ciudad confirmada por geocodificado inverso de las coordenadas. Los UUID se
-- generan en la migración (no provienen de PogoMap, que usa ids numéricos).

INSERT INTO gym (id, name, address, city, latitude, longitude) VALUES
  ('e0549350-d64f-4a30-ab90-2d747d41e3bb', 'José Camacho Carreño', 'Rotonda de San Francisco', 'Bucaramanga', 7.131263, -73.124753),
  ('e87020bc-63a3-4614-9739-bf0a7b35dbb1', 'Renovación Urbana', 'Cra 22 con calle 19', 'Bucaramanga', 7.129641, -73.123745),
  ('c79e2be5-396f-462d-84a5-663795f2d379', 'Mural Primaveral del Campo', 'Cra 20 con calle 19', 'Bucaramanga', 7.129492, -73.125598),
  ('58dd865a-4655-4871-b4a6-9de5bfc0265c', 'Instituto de Ciencias Administrativas', 'Cra 23 con calle 10', 'Bucaramanga', 7.137075, -73.124463),
  ('7a156236-8289-45d5-a731-3e85267701e3', 'Cancha La Mantequilla', 'Cra. 15 #114b - 09', 'Bucaramanga', 7.073846, -73.12618),
  ('78fb038b-71fa-497b-806c-dae253c4b112', 'La Vencidad', 'Vivero Arte y Naturaleza, autopista', 'Piedecuesta', 7.02869, -73.068449),
  ('7a3e5460-dd31-4dd1-b664-329ff64019ab', 'Virgen Maria', 'Altamira', 'Floridablanca', 7.083067, -73.089407);