/**
 * Exact 12 built-in pure-function assertions from specification Section 6.
 */
import { arabizeKnown, autoArabize, swapBytes } from './arabizer.js';
import { stretch } from './tatweel.js';

function check(name, expected, actual) {
  return { name, expected, actual, passed: expected === actual };
}

export function runSelfTests() {
  return [
    check('arab("MBC Masr")', 'ام بي سي مصر', arabizeKnown('MBC Masr') || ''),
    check('arab("beIN SPORTS HD2")', 'بي ان سبورت 2', arabizeKnown('beIN SPORTS HD2') || ''),
    check('arab("AD Sport 1 HD")', 'ابو ظبي الرياضية 1', arabizeKnown('AD Sport 1 HD') || ''),
    check('auto("AL SA3AA DRAMA")', 'الساعة دراما', autoArabize('AL SA3AA DRAMA').arabicName || ''),
    check('auto("Sada ElBalad Drama")', 'صدى البلد دراما', autoArabize('Sada ElBalad Drama').arabicName || ''),
    check('auto("ZILZAL MOSALSALAT")', 'زلزال مسلسلات', autoArabize('ZILZAL MOSALSALAT').arabicName || ''),
    check('auto("AL ALAM")', 'العالم', autoArabize('AL ALAM').arabicName || ''),
    check('auto("Al-Majd3")', 'المجد 3', autoArabize('Al-Majd3').arabicName || ''),
    check('stretch("الجزيرة", 1)', 'الـجـزيـرة', stretch('الجزيرة', 1)),
    check('stretch("الجزيرة", 2)', 'الــجــزيــرة', stretch('الجزيرة', 2)),
    check('swap("䄀氀")', 'Al', swapBytes('䄀氀')),
    check('swap(swap("MBC Masr"))', 'MBC Masr', swapBytes(swapBytes('MBC Masr'))),
  ];
}
