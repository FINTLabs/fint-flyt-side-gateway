package no.novari.flyt.side.gateway.instance.mapping

import no.novari.flyt.gateway.instance.exception.AbstractInstanceRejectedException

/** The document has no `format`, and its file name does not tell the media type either. */
class UnknownMediaTypeException(
    fileName: String,
) : AbstractInstanceRejectedException("No media type for file name '$fileName'. Set 'format' to the file's media type.")
