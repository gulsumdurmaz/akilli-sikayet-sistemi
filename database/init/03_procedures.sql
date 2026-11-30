CREATE OR REPLACE PROCEDURE sp_sla_devret()
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE sikayet AS s
    SET birim_id = b.ust_birim_id
    FROM birim AS b
    WHERE s.birim_id = b.id
      AND b.ust_birim_id IS NOT NULL
      AND s.durum IN ('acik', 'inceleniyor')
      AND s.son_tarih <= NOW();
END;
$$;
