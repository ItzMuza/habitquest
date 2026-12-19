export default function BookCover({ book, small = false }) {
  return (
    <div className={`cover ${small ? 'cover-sm' : ''}`} style={{ background: book.coverColor }}>
      <span className="cover-author">{book.author.toUpperCase()}</span>
      <span className="cover-title">{book.title}</span>
      <span className="cover-line" />
    </div>
  );
}
