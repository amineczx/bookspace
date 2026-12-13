import { HttpErrorResponse } from '@angular/common/http';

/** French message for each business error of the API. */
const DETAILS: [string, string][] = [
  ['already booked', 'Conflit : la salle est déjà réservée sur ce créneau.'],
  ['already cancelled', 'Cette réservation est déjà annulée.'],
  ['1 hour before', "Annulation possible jusqu'à 1 heure avant le début seulement."],
  ['in the past', 'Une réservation ne peut pas commencer dans le passé.'],
  ['between 30 minutes', 'Une réservation dure entre 30 minutes et 4 heures.'],
  ['Too many participants', 'Trop de participants pour la capacité de la salle.'],
  ['not active', 'Cette salle est désactivée.'],
  ['end must be after', 'La fin doit être après le début.'],
  ['go together', "Pour filtrer par horaire, l'heure de fin doit suivre l'heure de début."],
  ['Data conflict', 'Conflit : cette valeur est déjà utilisée (nom de salle ?).'],
];

export function errorMessage(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) {
    return 'Une erreur est survenue.';
  }
  const detail: string = error.error?.detail ?? '';
  const known = DETAILS.find(([part]) => detail.includes(part));
  if (known) {
    return known[1];
  }
  switch (error.status) {
    case 0:
      return 'Serveur injoignable.';
    case 400:
      return 'Demande refusée, vérifiez les champs.';
    case 403:
      return 'Action non autorisée.';
    case 404:
      return 'Élément introuvable.';
    case 409:
      return 'Conflit avec une autre modification.';
    default:
      return 'Une erreur est survenue.';
  }
}
