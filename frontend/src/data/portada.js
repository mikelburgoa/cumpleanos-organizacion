// Contenido provisional de la portada.
// Más adelante vendrá de la API (opiniones aprobadas, fotos de Cloudinary, días libres).

const foto = (id, ancho = 1400) =>
  `https://images.unsplash.com/${id}?auto=format&fit=crop&w=${ancho}&q=85`

export const IMAGENES = {
  merienda: foto('photo-1558636508-e0db3814bd1d', 600),
  familia: foto('photo-1511895426328-dc8714191300')
}

// Se calculará desde el calendario real
export const DISPONIBILIDAD = { sabadosLibres: 4, mes: 11 } // mes: 0 = enero

// Las opiniones se muestran tal como las escribió la familia (no se traducen).
// La sección solo aparece si hay al menos MIN_OPINIONES.
export const MIN_OPINIONES = 2
export const OPINIONES = [
  { texto: 'Nosotros solo tuvimos que abrir la puerta del jardín. Nuestra hija todavía habla de su fiesta de sirenas.', autor: 'Laura y Pau · Fiesta de sirenas en Sant Lluís', estrellas: 5 },
  { texto: 'Marta entendió enseguida lo que imaginábamos. Todo estaba precioso y los niños no pararon de disfrutar.', autor: 'Clara y Joan · Fiesta en Maó', estrellas: 5 }
]

export const FIESTAS_RECIENTES = [
  { imagen: foto('photo-1513151233558-d860c5398176', 900), alt: { es: 'Decoración marina para una fiesta de sirenas', ca: 'Decoració marina per a una festa de sirenes' }, pie: { es: 'Sirenas · Sant Lluís · 6 años', ca: 'Sirenes · Sant Lluís · 6 anys' } },
  { imagen: foto('photo-1492684223066-81342ee5ff30', 900), alt: { es: 'Mesa de cumpleaños decorada con flores', ca: "Taula d'aniversari decorada amb flors" }, pie: { es: 'Jardín mágico · Maó · 5 años', ca: 'Jardí màgic · Maó · 5 anys' } },
  { imagen: foto('photo-1531058020387-3be344556be6', 900), alt: { es: 'Celebración infantil al aire libre', ca: "Celebració infantil a l'aire lliure" }, pie: { es: 'Aventura safari · Alaior · 7 años', ca: 'Aventura safari · Alaior · 7 anys' } },
  { imagen: foto('photo-1511795409834-ef04bbd61622', 900), alt: { es: 'Decoración festiva preparada para un cumpleaños', ca: 'Decoració festiva preparada per a un aniversari' }, pie: { es: 'Fondo del mar · Es Castell · 4 años', ca: 'Fons del mar · Es Castell · 4 anys' } },
  { imagen: foto('photo-1511895426328-dc8714191300', 900), alt: { es: 'Familia celebrando un cumpleaños', ca: 'Família celebrant un aniversari' }, pie: { es: 'Pequeña gran aventura · Ferreries · 8 años', ca: 'Petita gran aventura · Ferreries · 8 anys' } },
  { imagen: foto('photo-1478146896981-b80fe463b330', 900), alt: { es: 'Detalles de una fiesta al aire libre', ca: "Detalls d'una festa a l'aire lliure" }, pie: { es: 'Fiesta entre flores · Ciutadella · 6 años', ca: 'Festa entre flors · Ciutadella · 6 anys' } }
]
