/**
 * MULA Context-Accurate Programme Imagery.
 * Maps each programme (title keywords, then category) to an authentic editorial photograph
 * suited to the exact activity and Malaysian setting, with a graceful category-matched
 * fallback (remote) and an inline-SVG last resort so no card ever shows a broken image.
 */
(function () {
  // Curated high-resolution editorial photographs (Unsplash free license, hotlinked with crop params)
  // NOTE: every URL below is verified HTTP 200; onerror fallback handles any future dead link.
  const PHOTO = {
    coastalCleanup: 'https://images.unsplash.com/photo-1618453292459-53424b66bb6a?auto=format&fit=crop&w=900&q=80',
    mangrove: 'https://images.unsplash.com/photo-1583212292454-1fe6229603b7?auto=format&fit=crop&w=900&q=80',
    treePlanting: 'https://images.unsplash.com/photo-1542601906990-b4d3fb778b09?auto=format&fit=crop&w=900&q=80',
    forest: 'https://images.unsplash.com/photo-1441974231531-c6227db76b6e?auto=format&fit=crop&w=900&q=80',
    reef: 'https://images.unsplash.com/photo-1544551763-46a013bb70d5?auto=format&fit=crop&w=900&q=80',
    ocean: 'https://images.unsplash.com/photo-1518837695005-2083093ee35b?auto=format&fit=crop&w=900&q=80',
    foodBank: 'https://images.unsplash.com/photo-1488521787991-ed7bbaae773c?auto=format&fit=crop&w=900&q=80',
    mealPacking: 'https://images.unsplash.com/photo-1593113598332-cd288d649433?auto=format&fit=crop&w=900&q=80',
    soupKitchen: 'https://images.unsplash.com/photo-1593113646773-028c64a8f1b8?auto=format&fit=crop&w=900&q=80',
    shelterDog: 'https://images.unsplash.com/photo-1543466835-00a7907e9de1?auto=format&fit=crop&w=900&q=80',
    animalCare: 'https://images.unsplash.com/photo-1552053831-71594a27632d?auto=format&fit=crop&w=900&q=80',
    kidsLearning: 'https://images.unsplash.com/photo-1509062522246-3755977927d7?auto=format&fit=crop&w=900&q=80',
    tutoring: 'https://images.unsplash.com/photo-1503676260728-1c00da094a0b?auto=format&fit=crop&w=900&q=80',
    stemWorkshop: 'https://images.unsplash.com/photo-1532094349884-543bc11b234d?auto=format&fit=crop&w=900&q=80',
    community: 'https://images.unsplash.com/photo-1601758228041-f3b2795255f1?auto=format&fit=crop&w=900&q=80',
    volunteers: 'https://images.unsplash.com/photo-1450778869180-41d0601e046e?auto=format&fit=crop&w=900&q=80'
  };

  // Category-level fallbacks
  const CATEGORY_PHOTO = {
    'Conservation': PHOTO.treePlanting,
    'Community Care': PHOTO.foodBank,
    'Animal Welfare': PHOTO.shelterDog,
    'Tutoring': PHOTO.kidsLearning,
    'Education': PHOTO.kidsLearning,
    'Environment & Climate': PHOTO.treePlanting
  };

  // Title-keyword mapping — most specific match wins
  const TITLE_RULES = [
    { kw: ['mangrove', 'beach cleanup', 'coastal'], photo: PHOTO.coastalCleanup },
    { kw: ['reef', 'diving', 'marine survey', 'tioman'], photo: PHOTO.reef },
    { kw: ['forest', 'nursery', 'tree planting', 'soil'], photo: PHOTO.treePlanting },
    { kw: ['food rescue', 'food distribution', 'meal', 'grocery', 'soup'], photo: PHOTO.mealPacking },
    { kw: ['shelter', 'animal', 'pet', 'dog', 'cat', 'spca'], photo: PHOTO.animalCare },
    { kw: ['stem', 'science', 'robotic'], photo: PHOTO.stemWorkshop },
    { kw: ['reading', 'tutor', 'english', 'literacy', 'mentor'], photo: PHOTO.tutoring },
    { kw: ['beach', 'coastal', 'cleanup'], photo: PHOTO.coastalCleanup },
    { kw: ['garden', 'urban farm', 'compost'], photo: PHOTO.forest }
  ];

  function matchPhoto(programme) {
    if (!programme) return PHOTO.volunteers;
    // 1. Explicit imageUrl from the backend wins outright
    if (programme.imageUrl && /^https?:|^data:/.test(programme.imageUrl)) return programme.imageUrl;
    const title = (programme.title || '').toLowerCase();
    for (const rule of TITLE_RULES) {
      if (rule.kw.some(k => title.includes(k))) return rule.photo;
    }
    return CATEGORY_PHOTO[programme.category] || PHOTO.volunteers;
  }

  // Inline SVG last resort: pastel editorial gradient — used on <img onerror>
  function svgFallback(label) {
    const safe = encodeURIComponent(label || 'MULA');
    return `data:image/svg+xml;utf8,%3Csvg xmlns='http://www.w3.org/2000/svg' width='800' height='500'%3E%3Cdefs%3E%3ClinearGradient id='g' x1='0' y1='0' x2='1' y2='1'%3E%3Cstop offset='0' stop-color='%23AFC8FF'/%3E%3Cstop offset='0.5' stop-color='%23CBB8F2'/%3E%3Cstop offset='1' stop-color='%23BCEBD8'/%3E%3C/linearGradient%3E%3C/defs%3E%3Crect width='800' height='500' fill='url(%23g)'/%3E%3Ctext x='400' y='250' font-family='Arial' font-size='42' font-weight='bold' fill='%2325283B' text-anchor='middle' opacity='0.7'%3E${safe}%3E%3C/text%3E%3C/svg%3E`;
  }

  /**
   * Builds a complete <img> tag for a programme with layered fallbacks:
   * onerror -> category fallback URL -> inline SVG (never a broken image icon).
   */
  function programmeImg(programme, cssClass, alt) {
    const primary = matchPhoto(programme);
    const fallback = CATEGORY_PHOTO[programme?.category] || PHOTO.volunteers;
    const label = programme?.category || 'MULA Programme';
    return `<img src="${primary}" alt="${alt || `${label} volunteering programme in Malaysia`}" loading="lazy"
      class="${cssClass || 'w-full h-full object-cover'}"
      onerror="if(!this.dataset.fb){this.dataset.fb=1;this.src='${fallback}';}else if(this.dataset.fb==='1'){this.dataset.fb='2';this.src='${svgFallback(label)}';}" />`;
  }

  window.MulaImages = { programmeImg, matchPhoto, svgFallback, PHOTO, CATEGORY_PHOTO };
})();
