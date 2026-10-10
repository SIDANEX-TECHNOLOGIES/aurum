import { createI18n } from 'vue-i18n'

const messages = {
  en: {
    common: {
      appName: 'AURUM',
      platformSubtitle: 'White-Label Jewellery Platform',
      search: 'Search...',
      notifications: 'Notifications',
      profile: 'Profile',
      settings: 'Settings',
      logout: 'Logout',
      activeTenant: 'Active Tenant',
      switchTenant: 'Switch Tenant',
      dark: 'Dark Mode',
      light: 'Light Mode'
    },
    nav: {
      dashboard: 'Dashboard',
      schemes: 'Gold Schemes',
      rates: 'Daily Rates',
      digigold: 'Digi Gold',
      catalog: 'Catalogue',
      orders: 'Orders',
      inventory: 'Inventory & Tags',
      invoicing: 'GST Invoicing',
      accounts: 'Day Book & Ledgers',
      reports: 'Reports & Analytics',
      staff: 'Staff & Roles',
      customers: 'Customers & KYC',
      settings: 'Tenant Settings'
    },
    dashboard: {
      title: 'Back-Office Overview',
      subtitle: 'Real-time jewellery store management & performance metrics',
      goldRate24k: '24K Gold Rate / g',
      goldRate22k: '22K Gold Rate / g',
      silverRate: 'Silver Rate / g',
      activeSchemes: 'Active Chits',
      todayCollections: "Today's Collections",
      pendingKyc: 'Pending KYC',
      quickActions: 'Quick Actions',
      newEnrolment: 'New Scheme Enrolment',
      recordPayment: 'Record Payment',
      counterBilling: 'Counter Billing',
      updateRates: 'Update Rates'
    }
  },
  ta: {
    common: {
      appName: 'ஔரம்',
      platformSubtitle: 'நகைக்கடை மேலாண்மை தளம்',
      search: 'தேடுக...',
      notifications: 'அறிவிப்புகள்',
      profile: 'சுயவிவரம்',
      settings: 'அமைப்புகள்',
      logout: 'வெளியேறு',
      activeTenant: 'செயலில் உள்ள கடை',
      switchTenant: 'கடையை மாற்றுக',
      dark: 'இருண்ட பயன்முறை',
      light: 'வெளிச்ச பயன்முறை'
    },
    nav: {
      dashboard: 'முகப்பு பலகை',
      schemes: 'தங்க சேமிப்பு திட்டங்கள்',
      rates: 'இன்றைய விலை',
      digigold: 'டிஜி தங்கம்',
      catalog: 'நகை பட்டியல்',
      orders: 'ஆர்டர்கள்',
      inventory: 'இருப்பு & குறிச்சொல்',
      invoicing: 'ஜிஎஸ்டி ரசீது',
      accounts: 'நாள் குறிப்பேடு',
      reports: 'அறிக்கைகள்',
      staff: 'பணியாளர்கள்',
      customers: 'வாடிக்கையாளர்கள்',
      settings: 'அமைப்புகள்'
    },
    dashboard: {
      title: 'நிர்வாக மேலோட்டம்',
      subtitle: 'நிகழ்நேர நகைக்கடை மேலாண்மை மற்றும் புள்ளிவிவரங்கள்',
      goldRate24k: '24K தங்கம் / கிராம்',
      goldRate22k: '22K தங்கம் / கிராம்',
      silverRate: 'வெள்ளி / கிராம்',
      activeSchemes: 'செயலில் உள்ள சீட்டுகள்',
      todayCollections: 'இன்றைய வசூல்',
      pendingKyc: 'நிலுவையில் உள்ள கேஒய்சி',
      quickActions: 'விரைவு நடவடிக்கைகள்',
      newEnrolment: 'புதிய சீட்டு சேர்க்கை',
      recordPayment: 'பணம் பதிவு செய்',
      counterBilling: 'கவுண்டர் பில்லிங்',
      updateRates: 'விலையை புதுப்பி'
    }
  },
  hi: {
    common: {
      appName: 'औरम',
      platformSubtitle: 'ज्वैलरी स्टोर प्लेटफॉर्म',
      search: 'खोजें...',
      notifications: 'सूचनाएं',
      profile: 'प्रोफ़ाइल',
      settings: 'सेटिंग्स',
      logout: 'लॉग आउट',
      activeTenant: 'सक्रिय दुकान',
      switchTenant: 'दुकान बदलें',
      dark: 'डार्क मोड',
      light: 'लाइट मोड'
    },
    nav: {
      dashboard: 'डैशबोर्ड',
      schemes: 'स्वर्ण बचत योजनाएं',
      rates: 'दैनिक भाव',
      digigold: 'डिजी गोल्ड',
      catalog: 'कैटलॉग',
      orders: 'ऑर्डर',
      inventory: 'इन्वेंट्री और टैग',
      invoicing: 'जीएसटी बिलिंग',
      accounts: 'खाता बही',
      reports: 'रिपोर्ट और विश्लेषण',
      staff: 'कर्मचारी और भूमिकाएं',
      customers: 'ग्राहक और केवाईसी',
      settings: 'दुकान सेटिंग्स'
    },
    dashboard: {
      title: 'प्रबंधन अवलोकन',
      subtitle: 'रीयल-टाइम ज्वेलरी स्टोर प्रबंधन और मेट्रिक्स',
      goldRate24k: '24K सोना / ग्राम',
      goldRate22k: '22K सोना / ग्राम',
      silverRate: 'चांदी / ग्राम',
      activeSchemes: 'सक्रिय योजनाएं',
      todayCollections: 'आज का संग्रह',
      pendingKyc: 'लंबित केवाईसी',
      quickActions: 'त्वरित क्रियाएं',
      newEnrolment: 'नया योजना नामांकन',
      recordPayment: 'भुगतान दर्ज करें',
      counterBilling: 'काउंटर बिलिंग',
      updateRates: 'भाव अपडेट करें'
    }
  }
}

export const i18n = createI18n({
  legacy: false,
  locale: 'en',
  fallbackLocale: 'en',
  messages
})
