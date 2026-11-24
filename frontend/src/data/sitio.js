// Datos de contacto del negocio (de ejemplo: cambiar por los reales)
export const CONTACTO = {
  telefonoWhatsapp: '34600000000',
  email: 'hola@festesambmarta.com',
  instagram: 'https://instagram.com'
}

export function enlaceWhatsapp(mensaje = '') {
  const base = `https://wa.me/${CONTACTO.telefonoWhatsapp}`
  return mensaje ? `${base}?text=${encodeURIComponent(mensaje)}` : base
}
