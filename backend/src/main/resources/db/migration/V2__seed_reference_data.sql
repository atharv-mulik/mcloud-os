-- Canonical unified reference lists & default suppliers (FR-DATA-03, FR-PM-02)

INSERT INTO suppliers (name, default_terms, is_default) VALUES
('Zewin', 'Net 60', FALSE),
('Jason Mould', 'Net 60', FALSE),
('Hord', 'Net 60', TRUE),
('SunPe', 'Net 60', FALSE),
('ENL', 'Net 60', FALSE),
('Danke', 'Net 60', FALSE),
('Bole', 'Net 60', FALSE),
('HKWD', 'Net 60', FALSE),
('Prototek', 'Net 60', FALSE);

-- Portal Processes (8 canonical processes)
INSERT INTO reference_items (category, code, label, metadata, sort_order) VALUES
('PROCESS', 'INJECTION_MOLDING', 'Injection Molding', '{"toolingAsset":"Mold","websiteGroup":"Molding"}', 1),
('PROCESS', 'COMPRESSION_MOLDING', 'Compression Molding', '{"toolingAsset":"Forming Asset","websiteGroup":"Molding"}', 2),
('PROCESS', 'REACTION_INJECTION_MOLDING', 'Reaction Injection Molding', '{"toolingAsset":"Forming Asset","websiteGroup":"Molding"}', 3),
('PROCESS', 'ROTATIONAL_MOLDING', 'Rotational Molding', '{"toolingAsset":"Forming Asset","websiteGroup":"Forming"}', 4),
('PROCESS', 'VACUUM_FORMING', 'Vacuum Forming', '{"toolingAsset":"Forming Asset","websiteGroup":"Forming"}', 5),
('PROCESS', 'THERMOFORMING', 'Thermoforming', '{"toolingAsset":"Forming Asset","websiteGroup":"Forming"}', 6),
('PROCESS', 'DIE_CASTING', 'Die Casting', '{"toolingAsset":"Die","websiteGroup":"Die Cast"}', 7),
('PROCESS', 'EXTRUSIONS', 'Extrusions', '{"toolingAsset":"Tool / Mold / Die","websiteGroup":"Extrusions"}', 8);

-- Materials (unified across Customer & Sales)
INSERT INTO reference_items (category, code, label, metadata, sort_order) VALUES
('MATERIAL', 'ABS', 'ABS', '{"instantApproved":true}', 1),
('MATERIAL', 'PC_ABS', 'PC/ABS', '{"instantApproved":true}', 2),
('MATERIAL', 'PC', 'PC', '{"instantApproved":true}', 3),
('MATERIAL', 'PP', 'PP', '{"instantApproved":true}', 4),
('MATERIAL', 'NYLON', 'Nylon', '{"instantApproved":true}', 5),
('MATERIAL', 'NYLON_GF', 'Nylon+GF', '{"instantApproved":true}', 6),
('MATERIAL', 'POM', 'POM', '{"instantApproved":true}', 7),
('MATERIAL', 'HDPE', 'HDPE', '{"instantApproved":true}', 8),
('MATERIAL', 'PBT', 'PBT', '{"instantApproved":true}', 9),
('MATERIAL', 'TPE', 'TPE', '{"instantApproved":false}', 10),
('MATERIAL', 'CUSTOM', 'Custom', '{"instantApproved":false,"requiresFollowUp":true}', 11);

-- Colours
INSERT INTO reference_items (category, code, label, metadata, sort_order) VALUES
('COLOUR', 'NATURAL', 'Natural', '{"instantApproved":true}', 1),
('COLOUR', 'BLACK', 'Black', '{"instantApproved":true}', 2),
('COLOUR', 'WHITE', 'White', '{"instantApproved":true}', 3),
('COLOUR', 'CLEAR', 'Clear', '{"instantApproved":false}', 4),
('COLOUR', 'CUSTOM', 'Custom', '{"instantApproved":false,"requiresFollowUp":true}', 5);

-- Finishes (unified SPI-A/B/C so eligibility & pricing rules match consistently)
INSERT INTO reference_items (category, code, label, metadata, sort_order) VALUES
('FINISH', 'SPI-C3', 'SPI-C3', '{"instantApproved":true}', 1),
('FINISH', 'SPI-B3', 'SPI-B3', '{"instantApproved":true}', 2),
('FINISH', 'SPI-B2', 'SPI-B2', '{"instantApproved":true}', 3),
('FINISH', 'SPI-B1', 'SPI-B1', '{"instantApproved":true}', 4),
('FINISH', 'SPI-A3', 'SPI-A3', '{"instantApproved":false,"highCosmetic":true}', 5),
('FINISH', 'SPI-A2', 'SPI-A2', '{"instantApproved":false,"highCosmetic":true}', 6),
('FINISH', 'SPI-A1', 'SPI-A1', '{"instantApproved":false,"highCosmetic":true}', 7),
('FINISH', 'CUSTOM', 'Custom', '{"instantApproved":false,"requiresFollowUp":true}', 8);

-- Tolerances
INSERT INTO reference_items (category, code, label, sort_order) VALUES
('TOLERANCE', 'STANDARD', 'Standard', 1),
('TOLERANCE', 'TIGHT', 'Tight', 2),
('TOLERANCE', 'ISO_20457', 'ISO 20457', 3),
('TOLERANCE', 'GDT_CUSTOM', 'GD&T / Custom', 4);

-- Inspection
INSERT INTO reference_items (category, code, label, sort_order) VALUES
('INSPECTION', 'VISUAL', 'Visual Inspection', 1),
('INSPECTION', 'DIMENSIONAL', 'Dimensional to Drawing', 2),
('INSPECTION', 'FAI', 'First Article Inspection', 3),
('INSPECTION', 'PPAP_L3', 'PPAP Level 3', 4),
('INSPECTION', 'CMM', 'CMM Inspection', 5),
('INSPECTION', 'CUSTOM', 'Custom', 6);

-- Tool Life & Lead Time
INSERT INTO reference_items (category, code, label, sort_order) VALUES
('TOOL_LIFE', 'LT_10K', '< 10k Parts', 1),
('TOOL_LIFE', 'LT_50K', '< 50k Parts', 2),
('TOOL_LIFE', 'LT_100K', '< 100k Parts', 3),
('TOOL_LIFE', 'LT_500K', '< 500k Parts', 4),
('LEAD_TIME', 'T1_3_4W', '3-4 weeks for T1', 1),
('LEAD_TIME', 'EXPEDITED', 'Expedited', 2),
('LEAD_TIME', 'EXTENDED', 'Extended / flexible', 3);

-- Shipping Methods
INSERT INTO reference_items (category, code, label, sort_order) VALUES
('SHIPPING_METHOD', 'UPS_WW_EXPRESS', 'UPS Worldwide Express', 1),
('SHIPPING_METHOD', 'UPS_WW_SAVER', 'UPS Worldwide Saver', 2),
('SHIPPING_METHOD', 'FEDEX_INTL_PRIORITY', 'FedEx International Priority', 3),
('SHIPPING_METHOD', 'FEDEX_INTL_ECONOMY', 'FedEx International Economy', 4),
('SHIPPING_METHOD', 'DHL_EXPRESS', 'DHL Express Worldwide', 5),
('SHIPPING_METHOD', 'AIR_FREIGHT', 'Air Freight', 6),
('SHIPPING_METHOD', 'OCEAN_FREIGHT', 'Ocean Freight', 7),
('SHIPPING_METHOD', 'CUSTOMER_PICKUP', 'Customer Account Pickup', 8),
('SHIPPING_METHOD', 'EX_WORKS', 'Ex Works', 9),
('SHIPPING_METHOD', 'CUSTOM', 'Custom', 10);

-- Configurable Product Owner Policy Flags (Section 10.3)
INSERT INTO reference_items (category, code, label, metadata, sort_order) VALUES
('POLICY_SETTING', 'ORDER_TOTAL_MODE', 'Order Total Calculation Mode', '{"value":"TOOLING_PLUS_FIRST_BREAK"}', 1),
('POLICY_SETTING', 'REQUIRE_APPROVER_FOR_ORDER', 'Require Approver Role for Order', '{"value":false}', 2),
('POLICY_SETTING', 'SHOW_SALES_REVIEW_TO_CUSTOMER', 'Show Sales Review Status to Customer', '{"value":true}', 3),
('POLICY_SETTING', 'SHOW_ZONOS_TO_CUSTOMER', 'Show Zonos DDP on Customer Quote', '{"value":true}', 4),
('POLICY_SETTING', 'ALLOW_REORDER_SPEC_OVERRIDES', 'Allow Reorder Spec Overrides', '{"value":true}', 5);
