use std::io::{self, Read};

const MAX_NAME: usize = 64;

pub struct Frame {
    pub name: String,
    pub body: Vec<u8>,
}

/// Reads one frame that a client sent to the public port.
pub fn read_frame(stream: &mut impl Read) -> io::Result<Frame> {
    let name = read_name(stream)?;
    let mut header = [0u8; 4];
    stream.read_exact(&mut header)?;
    let length = u32::from_be_bytes(header) as usize;
    let mut body = vec![0u8; length];
    stream.read_exact(&mut body)?;
    Ok(Frame { name, body })
}

fn read_name(stream: &mut impl Read) -> io::Result<String> {
    let mut length = [0u8; 1];
    stream.read_exact(&mut length)?;
    let length = length[0] as usize;
    if length == 0 || length > MAX_NAME {
        return Err(io::Error::new(io::ErrorKind::InvalidData, "bad name length"));
    }
    let mut name = vec![0u8; length];
    stream.read_exact(&mut name)?;
    String::from_utf8(name).map_err(|_| io::Error::new(io::ErrorKind::InvalidData, "name is not UTF-8"))
}
