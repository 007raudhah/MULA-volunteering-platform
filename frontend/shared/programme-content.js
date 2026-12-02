/**
 * MULA Programme Editorial Content — realistic Malaysian dummy details per programme.
 * Serves as frontend fallback content for the Programme Details page. Every programme in
 * data/programmes.txt has an entry here; unknown IDs fall back to PROGRAMME_CONTENT_TEMPLATE.
 */
(function () {
  const PROGRAMME_CONTENT = {
    'PRG-2001': {
      eyebrow: 'Environmental & Marine Ecology',
      creditHours: '+4.0 Co-Curricular Credit Hours',
      sdg: 'SDG 14: Life Below Water',
      regRef: '#MULA-REG-2026-0891',
      seatNo: 'Seat #18 (Reserved)',
      assignedSector: 'Sector B (Intertidal)',
      buddyTeam: 'Buddy Pair Team 04',
      emergencyName: 'Sarah Hakim (Sister)',
      emergencyPhone: '+60 12-987 6543',
      phone: '+60 12-345 6789',
      whatsappVerified: true,
      icLast4: 'UM-2022-8910',
      dietaryDisplay: 'Halal Packed Meal',
      dietaryNote: 'No Shellfish Allergy',
      shirtDisplay: 'Size M (Adult Unisex)',
      shirtNote: 'Provided during roll-call',
      transitDisplay: 'Free Shuttle Coach',
      transitNote: 'Subang Jaya LRT Hub',
      countdownNote: 'until roll-call',
      shuttleTitle: 'Free Volunteer Shuttle',
      shuttleBody: 'Coach departs from <strong>Subang Jaya LRT Hub (Bus Bay 3)</strong> promptly at <strong>06:30 AM</strong> sharp. Complimentary breakfast rolls and isotonic water will be distributed onboard. Return shuttle leaves Port Dickson at <strong>12:30 PM</strong>.',
      mapsLabel: 'Pantai Teluk Kemang (Gazebo 3)',
      mapsAddress: 'Batu 8, Jalan Pantai, 71050 Port Dickson, Negeri Sembilan',
      mapsCoords: 'GPS: 2.4832° N, 101.8541° E',
      mapsQuery: 'Pantai+Teluk+Kemang+Port+Dickson+Negeri+Sembilan',
      overview: [
        'Pantai Teluk Kemang in Port Dickson represents one of Negeri Sembilan\'s most celebrated coastal ecosystems. However, heavy seasonal recreational usage and maritime tidal drifts routinely deposit non-biodegradable plastics and discarded fishing gear across the shoreline, endangering coastal bird species and coral micro-fauna.',
        'In partnership with the <strong>UTM Marine Biology Department</strong> and the <strong>State Fisheries Department</strong>, MULA is mobilizing a 50-volunteer taskforce for a targeted Saturday morning conservation sweep. This initiative is formally accredited under the <strong>National Blue Horizon Initiative (SDG 14 Life Below Water)</strong>.'
      ],
      impactStats: [
        { value: '~450 kg', label: 'Target Debris Recovery' },
        { value: '1.5 km', label: 'Shoreline Sector Covered' },
        { value: '50 Max', label: 'Volunteer Cohort Size' }
      ],
      planNote: 'Buddy Pair System Enforced',
      actionPlan: [
        { no: '01', title: 'Beach Debris Collection', body: 'Comb designated 1.5 km shoreline sectors in buddy pairs to retrieve macro-rubber, bottles, styrofoam, and entangled fishing line.', note: 'Gloves & bags provided', icon: 'back_hand' },
        { no: '02', title: 'Waste Segregation & Sorting', body: 'Categorize gathered items at the central sorting tent into PET bottles, hard polymers, metal scrap, and hazardous marine ropes.', note: '4-stream recycling system', icon: 'recycling' },
        { no: '03', title: 'Microplastics Quad-Sampling', body: 'Assist UTM marine researchers in taking 50cm × 50cm sand quadrat samples and sifting sediments using brass field sieves.', note: 'Research data credit', icon: 'science' },
        { no: '04', title: 'Data Logging & Digital Log', body: 'Calibrate hanging scales and log total weight directly into the MULA Environmental Database for official record assurance.', note: 'Verified MULA log sync', icon: 'fact_check' }
      ],
      itinerary: [
        { time: '06:30 - 07:30 AM', title: 'Free Shuttle Boarding & Transit', body: 'Depart from LRT Subang Jaya Bus Bay 3. Light breakfast rolls distributed.', icon: 'directions_bus', tone: 'blue' },
        { time: '07:45 - 08:15 AM', title: 'Volunteer Check-in & Gear Distribution', body: 'Arrival at Teluk Kemang Gazebo 3. Show MULA QR pass, receive safety briefing, and collect heavy-duty cotton gloves.', icon: 'badge', tone: 'lavender' },
        { time: '08:15 - 10:45 AM', title: 'Active Coastal Clean-up & Microplastic Sieve Quad-Sampling', body: 'Shoreline sweep across the 1.5 km expanse. Marine biology research groups perform concurrent sediment sampling.', icon: 'cleaning_services', tone: 'mint' },
        { time: '10:45 - 11:30 AM', title: 'Central Weigh-In & Marine Biology Debrief', body: 'Tallying total kilograms recovered, sorting into municipal recycling trucks, and a 15-minute key takeaway talk by UTM researchers.', icon: 'scale', tone: 'pink' },
        { time: '11:30 AM - 12:30 PM', title: 'Complimentary Halal Bento Lunch & Digital Sign-off', body: 'Cold electrolyte replenishment, packaged lunch boxes distributed. Digital QR sign-off for immediate co-curricular hour accreditation. Volunteer shuttle departs back at 12:30 PM.', icon: 'restaurant', tone: 'mint' }
      ],
      requirements: [
        { label: 'Age Limit:', text: 'Open to youths aged 18 and above (Guardians must accompany minors).' },
        { label: 'Experience:', text: 'No prior marine or scientific training required.' },
        { label: 'Fitness:', text: 'Moderate physical stamina (continuous beach walking and light lifting, 10kg).' },
        { label: 'Dress Code:', text: 'Covered sports shoes or trail boots (strictly no open-toe sandals due to sharp marine debris).' },
        { label: 'What to bring:', text: 'Personal reusable water tumbler (min 1L), reef-safe sunblock, and a change of clothes.' }
      ],
      provided: [
        'Heavy-duty cotton MULA volunteer gloves & high-gauge bio-collection sacks.',
        'Official Co-Curricular Digital Certificate with verifiable QR accreditation (+4.0 hours).',
        'Individually packaged Halal bento lunch & cold electrolyte refill stations.',
        'On-site First Aid certified officer and emergency response kit.'
      ],
      providedNote: 'Note: T-shirts are distributed during morning roll-call based on your pre-selected size.'
    },

    'PRG-2002': {
      eyebrow: 'Urban Forestry & Biodiversity',
      creditHours: '+3.5 Co-Curricular Credit Hours',
      sdg: 'SDG 15: Life on Land',
      regRef: '#MULA-REG-2026-0892',
      seatNo: 'Seat #07 (Reserved)',
      assignedSector: 'Zone C (Nursery Beds)',
      buddyTeam: 'Potting Crew Team 02',
      emergencyName: 'Imran Hakim (Brother)',
      emergencyPhone: '+60 13-221 8845',
      phone: '+60 17-882 4410',
      whatsappVerified: true,
      icLast4: 'UM-2023-4417',
      dietaryDisplay: 'Vegetarian Lunch Box',
      dietaryNote: 'No Peanuts (severe)',
      shirtDisplay: 'Size M (Adult Unisex)',
      shirtNote: 'Provided during roll-call',
      transitDisplay: 'Free Shuttle Van',
      transitNote: 'Bangsar LRT Station',
      countdownNote: 'until assembly',
      shuttleTitle: 'Free Nursery Shuttle',
      shuttleBody: 'Van departs from <strong>Bangsar LRT Station (Pick-up Bay)</strong> at <strong>07:45 AM</strong>. Tools, gloves and seedling trays are pre-staged at the nursery. Return trip leaves Bangsar at <strong>01:00 PM</strong>.',
      mapsLabel: 'Free Tree Society Nursery (Gate C)',
      mapsAddress: 'Jalan Templer, Seksyen 10, 46000 Petaling Jaya, Selangor',
      mapsCoords: 'GPS: 3.1333° N, 101.6869° E',
      mapsQuery: 'Free+Tree+Society+Bangsar+Kuala+Lumpur',
      overview: [
        'The Bangsar ridge urban fragment is one of the last green corridors connecting Bukit Gasing to the Klang River basin. Rapid undergrowth clearance and invasive species have reduced native seedling survival rates across the reserve in recent years.',
        'Working alongside <strong>Free Tree Society botanists</strong> and the <strong>Dewan Bandaraya KL landscaping unit</strong>, volunteers will propagate 300 native rainforest saplings and map biodiversity plots. This programme is accredited under the <strong>Green Kuala Lumpur Initiative (SDG 15 Life on Land)</strong>.'
      ],
      impactStats: [
        { value: '300', label: 'Native Saplings Propagated' },
        { value: '12', label: 'Rainforest Species Handles' },
        { value: '40 Max', label: 'Volunteer Cohort Size' }
      ],
      planNote: 'Potting Crew System Enforced',
      actionPlan: [
        { no: '01', title: 'Seed Sorting & Media Prep', body: 'Sanitize poly bags, mix coco-peat and compost media at the correct 3:1 ratio for native species germination.', note: 'Media ratio briefing given', icon: 'grass' },
        { no: '02', title: 'Sapling Potting & Tagging', body: 'Transfer germinated seedlings into nursery bags, tag each with GPS species metadata for survival tracking.', note: 'Species ID sheet provided', icon: 'potted_plant' },
        { no: '03', title: 'Biodiversity Quadrat Mapping', body: 'Walk 10m × 10m forest plots recording canopy cover and undergrowth density for the botanical survey.', note: 'Contributes to city data', icon: 'map' },
        { no: '04', title: 'Nursery Hygiene & Tool Care', body: 'Wash and stomp trays, sterilize secateurs, and reorganize the shade house for the next propagation cycle.', note: 'Tool care training given', icon: 'cleaning_services' }
      ],
      itinerary: [
        { time: '07:45 - 08:15 AM', title: 'Shuttle Van Pickup & Transit', body: 'Meet at Bangsar LRT Pick-up Bay. Briefing on nursery safety en route.', icon: 'directions_bus', tone: 'blue' },
        { time: '08:15 - 08:45 AM', title: 'Check-in & Tool Distribution', body: 'Sign the digital attendance sheet, collect gloves and aprons at Gate C.', icon: 'badge', tone: 'lavender' },
        { time: '08:45 - 11:15 AM', title: 'Potting Line & Quadrat Mapping', body: 'Rotating crew stations: potting line, media prep, and forest plot mapping with the botanists.', icon: 'potted_plant', tone: 'mint' },
        { time: '11:15 - 12:15 PM', title: 'Nursery Care & Botanist Debrief', body: 'Watering rotation, shade house tidy-up, and a short talk on urban forest connectivity.', icon: 'forest', tone: 'pink' },
        { time: '12:15 - 01:00 PM', title: 'Vegetarian Lunch & QR Sign-off', body: 'Packed vegetarian lunch boxes and cold drinks. Digital sign-off credits +3.5 co-curricular hours. Van departs 01:00 PM.', icon: 'restaurant', tone: 'mint' }
      ],
      requirements: [
        { label: 'Age Limit:', text: 'Open to youths aged 16 and above.' },
        { label: 'Experience:', text: 'None required — potting demonstrations run every 30 minutes.' },
        { label: 'Fitness:', text: 'Light-moderate; repetitive squatting at the potting line and 1 km forest walks.' },
        { label: 'Dress Code:', text: 'Old t-shirt recommended (soil stains are guaranteed), covered shoes, long socks.' },
        { label: 'What to bring:', text: 'Reusable water bottle, rain poncho (nursery is semi-sheltered), insect repellent.' }
      ],
      provided: [
        'All potting media, poly bags, seeds and sterilized tools.',
        'Official Co-Curricular Digital Certificate with verifiable QR accreditation (+3.5 hours).',
        'Vegetarian packed lunch boxes and cold isotonic drinks.',
        'First Aid certified officer stationed at Gate C.'
      ],
      providedNote: 'Note: T-shirts are distributed during morning roll-call based on your pre-selected size.'
    },

    'PRG-2003': {
      eyebrow: 'Food Security & Community Care',
      creditHours: '+4.5 Co-Curricular Credit Hours',
      sdg: 'SDG 2: Zero Hunger',
      regRef: '#MULA-REG-2026-0893',
      seatNo: 'Seat #22 (Reserved)',
      assignedSector: 'Route 3 (Chow Kit Zone)',
      buddyTeam: 'Distribution Team 05',
      emergencyName: 'Nurul Aina (Mother)',
      emergencyPhone: '+60 19-556 3321',
      phone: '+60 11-2201 8834',
      whatsappVerified: true,
      icLast4: 'UM-2022-7723',
      dietaryDisplay: 'Halal Crew Meal',
      dietaryNote: 'No dietary restrictions',
      shirtDisplay: 'Size L (Adult Unisex)',
      shirtNote: 'Night-shift crew shirt',
      transitDisplay: 'Monorel / LRT',
      transitNote: 'Self-arrival, Hang Tuah',
      countdownNote: 'until briefing',
      shuttleTitle: 'Self-Arrival (Central KL)',
      shuttleBody: 'This is a <strong>night programme</strong> — no group shuttle is provided. Meet directly at <strong>Imbi Hub Main Lobby</strong> by <strong>05:45 PM</strong>. Hang Tuah LRT (Monorel & Ampang Line) is a 5-minute walk. volunteers under 21 require a signed guardian consent form.',
      mapsLabel: 'Kechara Imbi Distribution Hub',
      mapsAddress: 'Jalan Imbi, 55100 Kuala Lumpur, Wilayah Persekutuan Kuala Lumpur',
      mapsCoords: 'GPS: 3.1440° N, 101.7222° E',
      mapsQuery: 'Jalan+Imbi+Kechara+Kuala+Lumpur',
      overview: [
        'Every Saturday night, an estimated 300 urban poor and homeless individuals across central Kuala Lumpur depend on outreach kitchens for their only guaranteed hot meal of the day. Demand spikes sharply over the weekend when daytime drop-in centres close.',
        'MULA volunteers join <strong>Kechara Soup Kitchen\'s</strong> night operations — prepping 450 Halal hot meal packs and running distribution points along a 2 km city loop. Accredited under the <strong>National Food Rescue Alliance (SDG 2 Zero Hunger)</strong>.'
      ],
      impactStats: [
        { value: '450', label: 'Halal Hot Meal Packs' },
        { value: '2 km', label: 'City Distribution Loop' },
        { value: '30 Max', label: 'Volunteer Cohort Size' }
      ],
      planNote: 'Pair Distribution System Enforced',
      actionPlan: [
        { no: '01', title: 'Kitchen Prep & Packing Line', body: 'Assemble 450 Halal hot meal packs: rice, protein, vegetables and dessert on a timed 6-station packing line.', note: 'Food handler briefing required', icon: 'restaurant_menu' },
        { no: '02', title: 'Hygiene Kit Bundling', body: 'Bundle soap, towels and face masks into 150 hygiene kits alongside the meal cartons.', note: 'Kits pre-stocked', icon: 'sanitizer' },
        { no: '03', title: 'Street Distribution Teams', body: 'In buddy pairs, hand out meals at 5 designated contact points across the Bukit Bintang-Chow Kit loop.', note: 'Team lead escorts every pair', icon: 'volunteer_activism' },
        { no: '04', title: 'Welfare Reporting & Debrief', body: 'Log beneficiary counts and observations into the Kechara casework app for follow-up by social workers.', note: 'Sensitive data training given', icon: 'app_registration' }
      ],
      itinerary: [
        { time: '05:45 - 06:00 PM', title: 'Self-Arrival & Health Declaration', body: 'Meet at Imbi Hub Main Lobby. Food-handler briefing and hand sanitization protocol.', icon: 'login', tone: 'blue' },
        { time: '06:00 - 07:30 PM', title: 'Kitchen Packing Line', body: 'Timed assembly of 450 hot meal packs and 150 hygiene kits on the rotating line.', icon: 'restaurant_menu', tone: 'lavender' },
        { time: '07:30 - 09:30 PM', title: 'Night Distribution Loop', body: 'Buddy pairs deploy to 5 city contact points with team leads. Hot meals and hygiene kits distributed.', icon: 'route', tone: 'mint' },
        { time: '09:30 - 10:15 PM', title: 'Welfare Report & Debrief', body: 'Beneficiary counts logged in the casework app; sharing circle with the night coordinator.', icon: 'fact_check', tone: 'pink' },
        { time: '10:15 - 10:30 PM', title: 'Crew Meal & Digital Sign-off', body: 'Halal crew meal served. QR sign-off credits +4.5 co-curricular hours. Disperse via Hang Tuah LRT.', icon: 'restaurant', tone: 'mint' }
      ],
      requirements: [
        { label: 'Age Limit:', text: '18+. Volunteers under 21 require a signed guardian consent form.' },
        { label: 'Experience:', text: 'None. Mandatory 15-minute food-handler briefing on arrival.' },
        { label: 'Fitness:', text: 'Standing for 3-4 hours and carrying crate stacks up to 8 kg.' },
        { label: 'Dress Code:', text: 'Dark comfortable t-shirt, long pants, covered shoes, hair tied back (kitchen hygiene).' },
        { label: 'What to bring:', text: 'Face mask, hand sanitiser, and a small torch or phone light for the night loop.' }
      ],
      provided: [
        'Food-handler gloves, aprons and caps for kitchen stations.',
        'Official Co-Curricular Digital Certificate with verifiable QR accreditation (+4.5 hours).',
        'Halal crew meal and bottled water at sign-off.',
        'Team lead escorts and a night safety marshal for every distribution zone.'
      ],
      providedNote: 'Note: T-shirts are distributed during briefing based on your pre-selected size.'
    },

    'PRG-2004': {
      eyebrow: 'Animal Welfare & Rescue Care',
      creditHours: '+3.0 Co-Curricular Credit Hours',
      sdg: 'SDG 15: Life on Land',
      regRef: '#MULA-REG-2026-0894',
      seatNo: 'Seat #11 (Reserved)',
      assignedSector: 'Kennel Block C',
      buddyTeam: 'Enrichment Team 03',
      emergencyName: 'Rajesh Nair (Father)',
      emergencyPhone: '+60 12-778 9902',
      phone: '+60 16-330 7719',
      whatsappVerified: true,
      icLast4: 'UM-2023-3308',
      dietaryDisplay: 'Standard Crew Lunch',
      dietaryNote: 'Vegetarian option available',
      shirtDisplay: 'Size M (Adult Unisex)',
      shirtNote: 'Provided during roll-call',
      transitDisplay: 'Free Shelter Van',
      transitNote: 'Ampang LRT Station',
      countdownNote: 'until roll-call',
      shuttleTitle: 'Free Shelter Shuttle',
      shuttleBody: 'Van departs from <strong>Ampang LRT Station</strong> at <strong>08:00 AM</strong> sharp. The shelter is a 10-minute ride away. Return van leaves the shelter at <strong>12:45 PM</strong> after sign-off.',
      mapsLabel: 'SPCA Selangor (Ampang Jaya)',
      mapsAddress: 'Jalan 2/3, Ampang Jaya, 68000 Ampang, Selangor',
      mapsCoords: 'GPS: 3.1500° N, 101.7636° E',
      mapsQuery: 'SPCA+Selangor+Ampang',
      overview: [
        'SPCA Selangor\'s Ampang shelter currently houses over 140 rescued dogs and cats, with intake pressure peaking during the monsoon season. Kennel sanitation and enrichment are the two largest recurring volunteer needs — a single morning shift saves the resident staff roughly 30 staff-hours.',
        'Volunteers work directly with <strong>SPCA shelter care team</strong> across kennel blocks and cattery. This programme is accredited under the <strong>Klang Valley Animal Welfare Compact (SDG 15 Life on Land)</strong>.'
      ],
      impactStats: [
        { value: '140+', label: 'Resident Animals Cared For' },
        { value: '30 hrs', label: 'Staff Hours Saved Per Shift' },
        { value: '25 Max', label: 'Volunteer Cohort Size' }
      ],
      planNote: 'Enrichment Pair System Enforced',
      actionPlan: [
        { no: '01', title: 'Kennel Sanitization', body: 'Hose down and disinfect kennel Block C runs, refill water bowls, and replace bedding per shelter SOP.', note: 'Gloves & aprons provided', icon: 'sanitizer' },
        { no: '02', title: 'Feeding & Medication Rounds', body: 'Distribute portioned meals under staff supervision; note appetite changes for the shelter vet log.', note: 'Staff-supervised only', icon: 'restaurant' },
        { no: '03', title: 'Dog Enrichment Walks', body: 'Lead calm residents on supervised yard walks and run agility play to build adoption readiness.', note: 'Briefing for first-timers', icon: 'pets' },
        { no: '04', title: 'Adoption Profile Photography', body: 'Photograph residents for their online adoption profiles; friendly temperaments get priority studio slots.', note: 'Photos feed MULA gallery', icon: 'photo_camera' }
      ],
      itinerary: [
        { time: '08:00 - 08:15 AM', title: 'Shuttle Pickup & Transit', body: 'Meet at Ampang LRT Station pick-up point. Safety briefing en route to the shelter.', icon: 'directions_bus', tone: 'blue' },
        { time: '08:15 - 08:45 AM', title: 'Check-in & Animal Handling Briefing', body: 'Sign the digital sheet, collect gloves/aprons, and receive the animal handling safety briefing.', icon: 'badge', tone: 'lavender' },
        { time: '08:45 - 10:45 AM', title: 'Kennel Sanitization & Feeding Rounds', body: 'Rotating blocks: kennel wash-down, feeding rounds, and cattery care with the shelter team.', icon: 'sanitizer', tone: 'mint' },
        { time: '10:45 - 11:45 AM', title: 'Enrichment Walks & Adoption Photos', body: 'Supervised yard walks and adoption profile photography with the shelter photographer.', icon: 'pets', tone: 'pink' },
        { time: '11:45 AM - 12:45 PM', title: 'Crew Lunch & Digital Sign-off', body: 'Standard crew lunch (vegetarian option available). QR sign-off credits +3.0 hours. Van departs 12:45 PM.', icon: 'restaurant', tone: 'mint' }
      ],
      requirements: [
        { label: 'Age Limit:', text: 'Open to youths aged 16 and above.' },
        { label: 'Experience:', text: 'None required — mandatory animal-handling briefing for first-timers.' },
        { label: 'Fitness:', text: 'Moderate; hosing kennels, squatting, and 30-minute walking rotations.' },
        { label: 'Dress Code:', text: 'Old t-shirt and long pants strongly recommended, covered shoes with grip soles.' },
        { label: 'What to bring:', text: 'Change of clothes, personal water bottle, and tick repellent if you have sensitivities.' }
      ],
      provided: [
        'Heavy-duty gloves, aprons and disinfected equipment for all stations.',
        'Official Co-Curricular Digital Certificate with verifiable QR accreditation (+3.0 hours).',
        'Standard crew lunch (vegetarian option) and cold drinks.',
        'First Aid officer and animal behaviorist supervising all rotations.'
      ],
      providedNote: 'Note: T-shirts are distributed during morning roll-call based on your pre-selected size.'
    },

    'PRG-2005': {
      eyebrow: 'Education & Youth Mentorship',
      creditHours: '+3.0 Co-Curricular Credit Hours',
      sdg: 'SDG 4: Quality Education',
      regRef: '#MULA-REG-2026-0895',
      seatNo: 'Seat #05 (Reserved)',
      assignedSector: 'STEM Lab 2',
      buddyTeam: 'Reading Buddy Pair 01',
      emergencyName: 'Lim Wei Ling (Mother)',
      emergencyPhone: '+60 12-441 2207',
      phone: '+60 18-6640 5521',
      whatsappVerified: true,
      icLast4: 'UM-2023-5522',
      dietaryDisplay: 'Halal Packed Meal',
      dietaryNote: 'No Allergies',
      shirtDisplay: 'Size S (Adult Unisex)',
      shirtNote: 'Mentor shirt issued on-site',
      transitDisplay: 'Rapid KL Bus',
      transitNote: 'Self-arrival, Asia Jaya',
      countdownNote: 'until class start',
      shuttleTitle: 'Self-Arrival (PJ Cluster)',
      shuttleBody: 'No group shuttle for this programme. The community library is a <strong>5-minute walk from Asia Jaya LRT</strong>. Please arrive by <strong>08:15 AM</strong> for the mentor briefing. Parents\' consent letters for mentees are handled by the community centre.',
      mapsLabel: 'PJ Community Library (Level 2, STEM Lab)',
      mapsAddress: 'Jalan Templer, Seksyen 1, 46000 Petaling Jaya, Selangor',
      mapsCoords: 'GPS: 3.1090° N, 101.6399° E',
      mapsQuery: 'Petaling+Jaya+Community+Library',
      overview: [
        'B40 students in Sections 1-4 of Petaling Jaya consistently test below national averages in Year 6 science and English literacy, with limited access to enrichment programmes outside school hours. The community centre\'s weekend clinic is its most oversubscribed service.',
        'Volunteers mentor pupils aged 9-12 in hands-on STEM experiments and paired English reading under the guidance of <strong>MYReaders facilitators</strong>. Accredited under the <strong>PJ Smart Kids Initiative (SDG 4 Quality Education)</strong>.'
      ],
      impactStats: [
        { value: '60', label: 'Pupils Mentored Per Cycle' },
        { value: '2 hrs', label: '1-to-1 Reading Per Pupil' },
        { value: '35 Max', label: 'Volunteer Cohort Size' }
      ],
      planNote: '1-to-1 Buddy Pairing Enforced',
      actionPlan: [
        { no: '01', title: 'STEM Experiment Stations', body: 'Run 4 hands-on stations (circuits, water filtration, balloon rockets, volcano chemistry) with rotating pupil groups.', note: 'All materials pre-staged', icon: 'science' },
        { no: '02', title: 'Paired English Reading', body: '1-to-1 buddy reading of graded storybooks using the MYReaders levelled framework.', note: 'Reading logs provided', icon: 'menu_book' },
        { no: '03', title: 'Confidence Circles', body: 'Facilitate small-group show-and-tell circles so pupils present what they built or read.', note: 'Facilitation card given', icon: 'forum' },
        { no: '04', title: 'Progress Logging', body: 'Record pupil reading levels and science badges into the centre\'s tracker for teacher follow-up.', note: 'Feeds teacher dashboard', icon: 'trending_up' }
      ],
      itinerary: [
        { time: '08:15 - 08:45 AM', title: 'Self-Arrival & Mentor Briefing', body: 'Meet at Level 2 STEM Lab. Child-safeguarding briefing and station assignments.', icon: 'login', tone: 'blue' },
        { time: '08:45 - 10:15 AM', title: 'STEM Experiment Stations', body: 'Four rotating hands-on stations with pupil groups of 8-10 per facilitator.', icon: 'science', tone: 'lavender' },
        { time: '10:15 - 11:15 AM', title: 'Paired English Reading', body: '1-to-1 buddy reading blocks with graded storybooks and reading logs.', icon: 'menu_book', tone: 'mint' },
        { time: '11:15 - 11:45 AM', title: 'Confidence Circles & Presentation', body: 'Pupils present their experiments and stories to their buddy circles.', icon: 'forum', tone: 'pink' },
        { time: '11:45 AM - 12:30 PM', title: 'Closing Snack & Digital Sign-off', body: 'Snack packs for pupils, crew meal for mentors. QR sign-off credits +3.0 hours.', icon: 'restaurant', tone: 'mint' }
      ],
      requirements: [
        { label: 'Age Limit:', text: 'Open to youths aged 18 and above.' },
        { label: 'Experience:', text: 'No teaching experience needed — mentor briefing covers everything.' },
        { label: 'Fitness:', text: 'Light; seated reading sessions and standing station facilitation.' },
        { label: 'Dress Code:', text: 'Smart-casual, modest attire suitable for a children\'s learning environment.' },
        { label: 'What to bring:', text: 'Patience and enthusiasm; all teaching materials are provided.' }
      ],
      provided: [
        'Full STEM station kits, graded storybooks and reading log booklets.',
        'Official Co-Curricular Digital Certificate with verifiable QR accreditation (+3.0 hours).',
        'Mentor crew meal and pupil snack packs.',
        'Child-safeguarding briefing and a centre coordinator on-site throughout.'
      ],
      providedNote: 'Note: Mentor shirts are issued on-site based on your pre-selected size.'
    },

    'PRG-2006': {
      eyebrow: 'Marine Research & Reef Ecology',
      creditHours: '+5.0 Co-Curricular Credit Hours',
      sdg: 'SDG 14: Life Below Water',
      regRef: '#MULA-REG-2026-0896',
      seatNo: 'Seat #09 (Reserved)',
      assignedSector: 'Transect Line 2 (5m)',
      buddyTeam: 'Survey Buddy Pair 02',
      emergencyName: 'Halimah Yusof (Sister)',
      emergencyPhone: '+60 13-665 8830',
      phone: '+60 14-2027 6614',
      whatsappVerified: true,
      icLast4: 'UM-2022-6619',
      dietaryDisplay: 'Halal Island Meal',
      dietaryNote: 'No Shellfish Allergy',
      shirtDisplay: 'Size M (Adult Unisex)',
      shirtNote: 'Rash guard issued on-site',
      transitDisplay: 'Ferry + Speedboat',
      transitNote: 'Mersing Jetty Assembly',
      countdownNote: 'until jetty assembly',
      shuttleTitle: 'Jetty Assembly (Mersing)',
      shuttleBody: 'Volunteers assemble at <strong>Mersing Jetty by 07:00 AM</strong> for the 07:30 AM speedboat transfer to Pulau Tioman (approx. 1.5 hours). Overnight chalet share is included for volunteers travelling from KL the night before — coordinate via the RAFIQ group chat. Basic swim comfort is required; no scuba certification needed.',
      mapsLabel: 'Marine Park Centre, Kampung Tekek, Pulau Tioman',
      mapsAddress: 'Kampung Tekek, 26800 Pulau Tioman, Rompin District, Pahang',
      mapsCoords: 'GPS: 2.8167° N, 104.1500° E',
      mapsQuery: 'Tioman+Island+Marine+Park+Tekek',
      overview: [
        'Pulau Tioman\'s fringing reefs host over 500 coral fish species but face mounting anchor damage and bleaching stress from warming sea surface temperatures. Reef Check Malaysia\'s annual citizen survey directly feeds the Marine Park Department\'s zoning decisions.',
        'Certified survey swimmers join <strong>Reef Check Malaysia researchers</strong> for transect-line indicator surveys of fish, invertebrates and substrate health. Accredited under the <strong>National Blue Horizon Initiative (SDG 14 Life Below Water)</strong> — this is the highest credit-hour programme on MULA.'
      ],
      impactStats: [
        { value: '500+', label: 'Reef Species Catalogued' },
        { value: '4', label: 'Transect Lines Surveyed' },
        { value: '20 Max', label: 'Volunteer Cohort Size' }
      ],
      planNote: 'Survey Buddy Pair System Enforced',
      actionPlan: [
        { no: '01', title: 'Reef Fish Indicator Count', body: 'Snorkel 50m transect lines recording indicator fish species and sizes on waterproof slates.', note: 'ID slate provided', icon: 'set_meal' },
        { no: '02', title: 'Invertebrate & Impact Survey', body: 'Count sea cucumbers, urchins and crown-of-thorns starfish; log anchor damage and bleaching signs.', note: 'Research data credit', icon: 'water' },
        { no: '03', title: 'Substrate Point-Intercept', body: 'Record hard coral, soft coral, rock, sand and rubble coverage at fixed metre points along the line.', note: 'Feeds national dataset', icon: 'statistics' },
        { no: '04', title: 'Data Consolidation & Debrief', body: 'Enter slate data into the Reef Check database with researchers; evening ecology debrief at the chalet.', note: 'Verified MULA log sync', icon: 'fact_check' }
      ],
      itinerary: [
        { time: '07:00 - 07:30 AM', title: 'Mersing Jetty Assembly', body: 'Meet at Mersing Jetty ticketing hall. Snorkel gear check and waterproof slate assignment.', icon: 'directions_boat', tone: 'blue' },
        { time: '07:30 - 09:00 AM', title: 'Speedboat Transfer to Tioman', body: '1.5-hour transfer to Kampung Tekek. Marine Park conservation fee collected on arrival.', icon: 'sailing', tone: 'lavender' },
        { time: '09:00 - 12:00 PM', title: 'Morning Transect Surveys', body: 'Two 50m transect surveys at 5m depth: fish indicators, invertebrates and substrate records.', icon: 'scuba_diving', tone: 'mint' },
        { time: '12:00 - 01:30 PM', title: 'Island Lunch & Gear Rinse', body: 'Halal island meal at the chalet. Rinse and hang gear for the afternoon session.', icon: 'restaurant', tone: 'pink' },
        { time: '02:30 - 05:00 PM', title: 'Afternoon Survey & Data Consolidation', body: 'Two more transects, then enter slate data with researchers. Evening ecology debrief; QR sign-off credits +5.0 hours.', icon: 'fact_check', tone: 'mint' }
      ],
      requirements: [
        { label: 'Age Limit:', text: 'Open to youths aged 18 and above.' },
        { label: 'Experience:', text: 'Basic swim comfort required (200m + 10 min float). No scuba certification needed — surveys are snorkel-based.' },
        { label: 'Fitness:', text: 'Strong; 4 snorkel sessions of up to 60 minutes each over the day.' },
        { label: 'Dress Code:', text: 'Rash guard and board shorts (issued on-site), reef-safe sunblock only.' },
        { label: 'What to bring:', text: 'Personal snorkel set if you own one, motion-sickness tablets, dry bag, and reef-safe sunblock (mineral, no oxybenzone).' }
      ],
      provided: [
        'Snorkel gear, waterproof survey slates and Reef Check ID sheets.',
        'Official Co-Curricular Digital Certificate with verifiable QR accreditation (+5.0 hours).',
        'Island meals, Marine Park conservation fee and speedboat transfers.',
        'Reef Check Malaysia researcher supervision and chalet first-aid support.'
      ],
      providedNote: 'Note: Rash guards are issued on-site based on your pre-selected size.'
    }
  };

  // NGO dossier enrichment per programme (extends the backend NGO payload)
  const NGO_ENRICHMENT = {
    'PRG-2001': { founded: 2018, rating: '4.9', reviews: 142, drives: 48, fieldLead: 'Sarah Wong', fieldRole: 'Lead Field Coordinator • On-site safety & logistics coordinator', fieldPhone: '+60 19-321 0098', blurb: 'Nationally accredited marine protection society dedicated to shoreline biodiversity preservation, microplastic research, and youth environmental stewardship across peninsular Malaysia.' },
    'PRG-2002': { founded: 2013, rating: '4.8', reviews: 98, drives: 61, fieldLead: 'Adilah Rahman', fieldRole: 'Nursery Manager • Species selection & propagation trainer', fieldPhone: '+60 16-442 7715', blurb: 'Community-run nursery collective that has distributed over 12,000 free native saplings across the Klang Valley since 2013, partnering with schools and residents\' associations.' },
    'PRG-2003': { founded: 2006, rating: '4.9', reviews: 210, drives: 156, fieldLead: 'David Cheah', fieldRole: 'Night Operations Lead • Kitchen safety & street distribution coordinator', fieldPhone: '+60 12-990 4512', blurb: 'Nationally registered food security NGO serving hot meals, hygiene kits and casework support to urban poor communities across central Kuala Lumpur every single night.' },
    'PRG-2004': { founded: 2007, rating: '4.7', reviews: 165, drives: 89, fieldLead: 'Farah Idris', fieldRole: 'Shelter Supervisor • Animal handling & volunteer safety trainer', fieldPhone: '+60 17-338 6624', blurb: 'Selangor\'s longest-running animal welfare shelter, rehoming over 400 dogs and cats annually while championing neuter-release and humane education programmes.' },
    'PRG-2005': { founded: 2019, rating: '4.8', reviews: 77, drives: 34, fieldLead: 'Chong Mei Ling', fieldRole: 'Programme Director • Curriculum design & mentor onboarding', fieldPhone: '+60 11-552 3308', blurb: 'Education collective running weekend literacy and STEM clinics for B40 pupils in Petaling Jaya, built on the national MYReaders levelled reading framework.' },
    'PRG-2006': { founded: 2003, rating: '5.0', reviews: 88, drives: 52, fieldLead: 'Prof. Nik Zainal', fieldRole: 'Principal Researcher • Reef ecology & citizen science lead', fieldPhone: '+60 19-771 2240', blurb: 'Reef conservation NGO operating the longest-running citizen-science reef survey network in Malaysia, directly informing Marine Park zoning policy since 2003.' }
  };

  // Generic template for unknown programme IDs (fallback so the page never breaks)
  const PROGRAMME_CONTENT_TEMPLATE = {
    eyebrow: 'Community Volunteering',
    creditHours: '+3.0 Co-Curricular Credit Hours',
    sdg: 'SDG 11: Sustainable Cities',
    regRef: '#MULA-REG-PENDING',
    seatNo: 'Seat allocated at roll-call',
    assignedSector: 'Assigned on event day',
    buddyTeam: 'Buddy team assigned on-site',
    emergencyName: 'Guardian / Family',
    emergencyPhone: 'Registered on profile',
    phone: 'Registered on profile',
    whatsappVerified: false,
    icLast4: 'IC verified by MULA',
    dietaryDisplay: 'As per saved profile',
    dietaryNote: 'Update in My Profile',
    shirtDisplay: 'As per saved profile',
    shirtNote: 'Issued at roll-call',
    transitDisplay: 'Per programme notice',
    transitNote: 'See shuttle info below',
    countdownNote: 'until event day',
    shuttleTitle: 'Volunteer Shuttle Notice',
    shuttleBody: 'Shuttle and assembly details for this programme will be confirmed by the organising NGO in the preparation email.',
    mapsLabel: 'Venue per programme notice',
    mapsAddress: 'Confirmed in the preparation email',
    mapsCoords: 'GPS coordinates pending',
    mapsQuery: 'Kuala+Lumpur',
    overview: ['Full programme overview will be published once the organising NGO finalizes the event dossier.'],
    impactStats: [
      { value: '—', label: 'Target Output' },
      { value: '—', label: 'Coverage' },
      { value: '—', label: 'Cohort Size' }
    ],
    planNote: 'Buddy Pair System Enforced',
    actionPlan: [
      { no: '01', title: 'On-Site Briefing', body: 'Detailed duty breakdown will be provided during the morning briefing.', note: 'Materials provided', icon: 'checklist' }
    ],
    itinerary: [
      { time: 'Event Day', title: 'Programme Itinerary', body: 'Full run-sheet will be published once finalized by the NGO.', icon: 'event', tone: 'blue' }
    ],
    requirements: [
      { label: 'Age Limit:', text: 'Refer to programme prerequisites.' },
      { label: 'Experience:', text: 'No prior experience required.' },
      { label: 'Dress Code:', text: 'Covered shoes and comfortable attire.' },
      { label: 'What to bring:', text: 'Water tumbler and sun protection.' }
    ],
    provided: [
      'Official Co-Curricular Digital Certificate with verifiable QR accreditation.',
      'On-site briefing, safety equipment and meals as stated in the preparation email.'
    ],
    providedNote: 'Note: T-shirts are distributed during roll-call based on your pre-selected size.'
  };

  function getContent(programmeId) {
    return PROGRAMME_CONTENT[programmeId] || PROGRAMME_CONTENT_TEMPLATE;
  }

  function getNgoEnrichment(programmeId) {
    return NGO_ENRICHMENT[programmeId] || { founded: null, rating: '—', reviews: 0, drives: 0, fieldLead: 'Field Coordinator', fieldRole: 'On-site safety & logistics coordinator', fieldPhone: '—', blurb: '' };
  }

  window.MulaProgrammeContent = { getContent, getNgoEnrichment, PROGRAMME_CONTENT, NGO_ENRICHMENT };
})();
