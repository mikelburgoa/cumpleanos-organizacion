// Imágenes fijas de la portada (provisionales, de Unsplash).
// Las fotos de fiestas y las opiniones ya vienen de la API.
const foto = (id, ancho = 1400) =>
  `https://images.unsplash.com/${id}?auto=format&fit=crop&w=${ancho}&q=85`

export const IMAGENES = {
  merienda: foto('photo-1558636508-e0db3814bd1d', 600),
  familia: foto('photo-1511895426328-dc8714191300')
}

// La sección de opiniones solo aparece si hay al menos estas aprobadas
export const MIN_OPINIONES = 2
