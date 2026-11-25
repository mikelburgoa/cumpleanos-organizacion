// ⚠️ DATOS DE EJEMPLO: cambiarlos por los reales antes de publicar la web.
// Todo lo que se muestra al público (pie, WhatsApp, privacidad, aviso legal) sale de aquí.

// Dirección pública de la web. Si se cambia a un dominio propio, actualizar también:
// index.html (og:url, og:image, datos estructurados), public/robots.txt y public/sitemap.xml
export const URL_SITIO = 'https://festes-amb-marta.pages.dev'

export const CONTACTO = {
  telefonoWhatsapp: '34622274783',
  email: 'hola@festesambmarta.com',
  instagram: 'https://instagram.com'
}

// Datos que exige la LSSI en el aviso legal y el RGPD en la política de privacidad
export const TITULAR = {
  nombre: '[NOMBRE Y APELLIDOS]',
  nif: '[NIF]',
  direccion: '[DIRECCIÓN POSTAL], Menorca'
}

/** Datos para rellenar los textos legales ({nombre}, {nif}, {direccion}, {email}). */
export const DATOS_LEGALES = { ...TITULAR, email: CONTACTO.email }

export function enlaceWhatsapp(mensaje = '') {
  const base = `https://wa.me/${CONTACTO.telefonoWhatsapp}`
  return mensaje ? `${base}?text=${encodeURIComponent(mensaje)}` : base
}
